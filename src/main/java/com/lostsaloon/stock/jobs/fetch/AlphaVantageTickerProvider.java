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

import com.google.gson.JsonObject;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.provider.AlphaVantage;
import com.lostsaloon.stock.provider.impl.AlphaVantageImpl;
import com.lostsaloon.stock.utils.Utils;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AlphaVantageTickerProvider extends FetchTickerData {
  private final Logger logger = LogManager.getLogger();

  public AlphaVantageTickerProvider(String ticker) {
    super(ticker);
  }

  @Override
  protected List<DailyTicker> fetchTickerDataFromProvider(String ticker) throws ConfigurationException {
    logger.traceEntry("Entering fetchTickerDataFromProvider");
    AlphaVantage alphaVantage = new AlphaVantageImpl(Utils.getAppConfiguration()
                                                          .getString("alphavantage.auth"));
    JsonObject resultObject = alphaVantage.getTimeSeriesDaily(ticker);
    if (resultObject == null) {
      return Collections.emptyList();
    }
    final JsonObject metaData = resultObject.getAsJsonObject("Meta Data");
    if (metaData == null) {
      return Collections.emptyList();
    }
    String sym = metaData.get("2. Symbol")
                         .getAsString();
    JsonObject dailyValues = resultObject.getAsJsonObject("Time Series (Daily)");
    List<DailyTicker> dailyResults = new ArrayList<>();
    dailyValues.entrySet()
               .forEach(s -> {
                 JsonObject value = s.getValue()
                                     .getAsJsonObject();
                 final Instant instant = Utils.getInstantAtTime(LocalDate.parse(s.getKey()), Utils.END_OF_MARKET);
                 DailyTicker dt = new DailyTicker(sym, instant);
                 dt.setStartPrice(value.get("1. open")
                                       .getAsDouble());
                 dt.setEndPrice(value.get("4. close")
                                     .getAsDouble());
                 dt.setHighPrice(value.get("2. high")
                                      .getAsDouble());
                 dt.setLowPrice(value.get("3. low")
                                     .getAsDouble());
                 dt.setVolume(value.get("5. volume")
                                   .getAsLong());
                 dailyResults.add(dt);
               });
    return dailyResults;
  }

  @Override
  public Method getMethod() {
    return Method.ALL;
  }
}
