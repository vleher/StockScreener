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

package com.lostsaloon.stock.jobs.load;

import static com.lostsaloon.stock.utils.DatabaseUtils.getTickerData;
import static com.lostsaloon.stock.utils.DatabaseUtils.getTickerList;

import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.utils.StockAppConstants;
import java.time.LocalDate;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ReloadDailyTickerData extends AbstractJob {
  private final Logger logger = LogManager.getLogger();

  public ReloadDailyTickerData(String ticker) {
    setTicker(ticker);
  }

  public ReloadDailyTickerData() {
    setTicker(null);
  }

  @Override
  public String call() {
    logger.traceEntry("Starting the reload of daily ticker data");
    final long startTime = System.nanoTime();
    // load data including today...
    LocalDate now = LocalDate.now()
                             .plusDays(1);
    if (StringUtils.isBlank(getTicker())) {
      reloadAllTickerData(now);
    } else {
      reloadTickerData(getTicker(), now);
    }
    final long endTime = System.nanoTime();
    logger.info("Reloaded {} data in {} secs. Ticker DB size: {}", getTicker() != null ? getTicker() : "ALL",
                (endTime - startTime) / 1e9, getTickerData().size());
    getCompletableFuture().complete(getName());
    return getName();
  }

  private void reloadAllTickerData(LocalDate now) {
    getTickerList().stream()
                   .forEach(ticker -> reloadTickerData(ticker, now));
  }

  private void reloadTickerData(String ticker, LocalDate now) {
    List<DailyTicker> dailyTickers = fetchDailyTicker(ticker, now, StockAppConstants.CORRELATION_DATA_POINTS
        + StockAppConstants.DAYS_TO_PREDICT_BEFORE + 10);
    dailyTickers.stream()
                .forEach(dailyTicker -> {
                  getTickerData().put(dailyTicker.getSymbol() + SEPARATOR + dailyTicker.getCurrentDateTime(), dailyTicker);
                });
  }

  @Override
  public Action getAction() {
    logger.traceEntry("Entering getAction");
    return Action.DATA_LOAD;
  }

  @Override
  public Integer getJobPriority() {
    logger.traceEntry("Entering getJobPriority");
    return StockAppConstants.PRIORITY_DATA_LOAD;
  }

  @Override
  public Method getMethod() {
    logger.traceEntry("Entering getMethod");
    return Method.ALL;
  }
}
