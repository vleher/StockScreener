/*
 *  Copyright 2021 viswadas leher <vleher@gmail.com>.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package com.lostsaloon.stock.jobs.fetch;

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class FetchTickerData extends AbstractJob {

  private final Logger logger = LogManager.getLogger();

  public FetchTickerData(String ticker) {
    setTicker(ticker);
  }

  @Override
  public String call() {
    logger.traceEntry("Starting Fetch Ticker Data Job");
    try {
      if (getTicker() != null && shouldFetch(getTicker())) {
        logger.debug("Fetching {} ticker data", getTicker());
        loadDataByTicker(getTicker());
      } else {
        logger.info("Ticker {} is up-to-date", getTicker());
      }
    } catch (Exception e) {
      logger.error("Fetching {} caused an error", getTicker());
      logger.catching(e);
    }
    logger.traceExit("Finished Fetch Ticker Data Job");
    getCompletableFuture().complete(getName());
    return getName();
  }

  private boolean shouldFetch(String ticker) {
    List<JobUpdateStatus> dbUpdate = fetchJobUpdateStatus(new JobUpdateStatus(ticker, getAction(), getMethod()));
    if (!dbUpdate.isEmpty()) {
      final JobUpdateStatus jobUpdateStatus = dbUpdate.get(0);
      if ((jobUpdateStatus.getLastUpdate() == null)) {
        return true;
      }
      Instant now = Instant.now();
      long hours = Duration.between(jobUpdateStatus.getLastUpdate(), now)
                           .toHours();
      logger.debug("fetch hours: {}", hours);

      ZonedDateTime zonedDateTime = now.atZone(ZoneOffset.UTC);
      int utcHour = zonedDateTime.getHour();
      int thresholdHour = StockAppConstants.FETCH_DATA_HOURS_INTERVAL;
      DayOfWeek dayOfWeek = zonedDateTime.getDayOfWeek();
      if (utcHour > 10 && dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY) {
        // Trading hours....(fetch about every hour)
        thresholdHour = Math.abs(21 - utcHour);
      }
      boolean shouldFetch = hours > thresholdHour;
      logger.info("Ticker {} last fetched at {} ({} hrs ago). UTC Hr: {} Threshold: {} Fetch Now: {}", ticker,
                  jobUpdateStatus.getLastUpdate(), hours, utcHour, thresholdHour, shouldFetch);
      return shouldFetch;
    }
    return true;
  }

  private boolean loadDataByTicker(String ticker) throws BlackBoxException, ConfigurationException, StockApplicationException {
    BlackBox<JobUpdateStatus> updateDatabase = DatabaseUtils.getDatabaseBlackBox();
    logger.debug("Ticker : {} is to be fetched", ticker);
    BlackBox<DailyTicker> tickerDatabase = DatabaseUtils.getDatabaseBlackBox();
    final List<DailyTicker> tickerData = fetchTickerDataFromProvider(ticker);
    // Fetch and Update data in the database
    if (!tickerData.isEmpty() && tickerDatabase.update(tickerData)) {
      logger.info("Updated {} data with {} rows", ticker, tickerData.size());
      updateDatabase.update(new JobUpdateStatus(ticker, getAction(), getMethod(), Instant.now()));
      return true;
    } else {
      logger.error("Could not update ticker data in DB : {} size: {}", ticker, tickerData.size());
    }
    return false;
  }

  @Override
  public Action getAction() {
    return Action.FETCH;
  }

  protected abstract List<DailyTicker> fetchTickerDataFromProvider(String ticker) throws ConfigurationException;

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_FETCH;
  }
}
