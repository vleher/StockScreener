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

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.provider.FinnHub;
import com.lostsaloon.stock.provider.impl.FinnHubImpl;
import com.lostsaloon.stock.provider.impl.FinnHubStockCandle;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class FinnHubTickerProvider extends FetchTickerData {
  private final Logger logger = LogManager.getLogger();

  public FinnHubTickerProvider(String ticker) {
    super(ticker);
  }

  @Override
  protected List<DailyTicker> fetchTickerDataFromProvider(String ticker) throws ConfigurationException {
    logger.traceEntry("Entering fetchTickerDataFromProvider");
    FinnHub finnHub = new FinnHubImpl(Utils.getAppConfiguration()
                                           .getString("finnhub.auth"));
    final Instant fromDate = Instant.now()
                                    .minus(StockAppConstants.MAX_DAYS_DATA_TO_FETCH, ChronoUnit.DAYS);
    String resultString = finnHub.getStockCandleData(ticker, fromDate, Instant.now(), "D");
    logger.debug("Result String: {}", resultString);
    if (resultString == null || resultString.contains("no_data")) {
      return Collections.emptyList();
    }
    FinnHubStockCandle finnHubStockCandle = null;
    try {
      finnHubStockCandle = new Gson().fromJson(resultString, FinnHubStockCandle.class);
    } catch (JsonSyntaxException e) {
      logger.catching(e);
      return Collections.emptyList();
    }

    logger.debug("parsed candle: {}", finnHubStockCandle);
    List<DailyTicker> dailyTickers = new ArrayList<>();
    if (finnHubStockCandle != null && finnHubStockCandle.getT() != null) {
      for (int i = 0; i < finnHubStockCandle.getT()
                                            .size(); i++) {
        final DailyTicker dt = new DailyTicker(ticker);
        dt.setEndPrice(finnHubStockCandle.getC()
                                         .get(i));
        dt.setHighPrice(finnHubStockCandle.getH()
                                          .get(i));
        dt.setLowPrice(finnHubStockCandle.getL()
                                         .get(i));
        dt.setStartPrice(finnHubStockCandle.getO()
                                           .get(i));
        dt.setVolume(finnHubStockCandle.getV()
                                       .get(i));
        final Instant t = Instant.ofEpochSecond(finnHubStockCandle.getT()
                                                                  .get(i));
        dt.setCurrentDateTime(Utils.getInstantAtTime(t, Utils.END_OF_MARKET));
        dailyTickers.add(dt);
        logger.debug("added {} : {}", i, dt);
      }
    }
    logger.debug("Converted to {} daily tickers for {}", dailyTickers.size(), ticker);
    return dailyTickers;
  }

  @Override
  public Method getMethod() {
    return Method.ALL;
  }
}
