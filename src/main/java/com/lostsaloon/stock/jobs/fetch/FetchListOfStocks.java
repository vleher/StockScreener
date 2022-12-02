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

import com.dydabo.blackbox.BlackBoxException;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.TickerData;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.provider.FinnHub;
import com.lostsaloon.stock.provider.impl.FinnHubImpl;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.io.IOException;
import java.io.StringReader;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class FetchListOfStocks extends AbstractJob {
  public static final String JOBNAME = "ALL";
  private final Logger logger = LogManager.getLogger();

  @Override
  public String call() throws Exception {
    logger.traceEntry("Entering fetch list of stocks");
    List<JobUpdateStatus> jobStatus = fetchJobUpdateStatus(new JobUpdateStatus(JOBNAME, Action.STOCK_LIST, Method.ALL));
    boolean update = true;
    if (shouldUpdate(jobStatus)) {
      // fetch and save the list of stocks
      //            update &= fetchAndStoreStockList("US", "XNGS");
      //            fetchAndStoreStockList("US", "XASE");
      //            fetchAndStoreStockList("US", "XNMS");
      //            fetchAndStoreStockList("US", "XNCM");
      //            update &= fetchAndStoreStockList("US", "XNYS");
      update = update && fetchAndStoreStockList("US", "");
    }
    if (update) {
      DatabaseUtils.getDatabaseBlackBox()
                   .update(new JobUpdateStatus(JOBNAME, Action.STOCK_LIST, Method.ALL, Instant.now()));
    }
    getCompletableFuture().complete(JOBNAME);
    return JOBNAME;
  }

  private boolean shouldUpdate(List<JobUpdateStatus> jobStatus) {
    if (jobStatus.isEmpty()) {
      return true;
    }

    Instant now = Instant.now();
    Instant lastUpdate = jobStatus.get(0)
                                  .getLastUpdate();
    return Duration.between(lastUpdate, now)
                   .toDays() > StockAppConstants.STOCK_LIST_FETCH_DURATION;
  }

  private boolean fetchAndStoreStockList(String exchange, String mic)
      throws ConfigurationException, StockApplicationException, BlackBoxException, IOException {
    logger.traceEntry("fetch and store stock list");
    FinnHub finnHub = new FinnHubImpl(Utils.getAppConfiguration()
                                           .getString("finnhub.auth"));
    String symbolListString = finnHub.getStockSymbolList(exchange, mic);
    JsonReader symbolReader = new JsonReader(new StringReader(symbolListString));

    Gson gson = new GsonBuilder().create();
    boolean update = true;
    int numberOfTickers = 0;

    symbolReader.beginArray();
    while (symbolReader.hasNext()) {
      try {
        TickerData tickerData = gson.fromJson(symbolReader, TickerData.class);
        update &= DatabaseUtils.<TickerData>getDatabaseBlackBox()
                               .update(tickerData);
        numberOfTickers++;
      } catch (IllegalArgumentException e) {
        logger.catching(e);
      }
    }
    symbolReader.endArray();

    logger.info("fetched a list of {} tickers for {} and mic {}", numberOfTickers, exchange, mic);
    return update;
  }

  @Override
  public Action getAction() {
    return Action.STOCK_LIST;
  }

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_FETCH;
  }

  @Override
  public Method getMethod() {
    return Method.ALL;
  }
}
