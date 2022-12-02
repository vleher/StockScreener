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
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.provider.yahoo.Quote;
import com.lostsaloon.stock.provider.yahoo.YahooChartMessage;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class YahooFinance extends FetchTickerData {
  private final Logger logger = LogManager.getLogger();

  public YahooFinance(String ticker) {
    super(ticker);
  }

  @Override
  protected List<DailyTicker> fetchTickerDataFromProvider(String ticker) throws ConfigurationException {
    logger.traceEntry("Entering fetchTickerDataFromProvider");
    final Instant fromDate = Instant.now()
                                    .minus(StockAppConstants.MAX_DAYS_DATA_TO_FETCH, ChronoUnit.DAYS);
    final String range = "1mo";
    final String interval = "1d";
    // URL : https://query1.finance.yahoo.com/v7/finance/chart/TSLA?interval=1d&range=1mo
    URI uri = URI.create(String.format("https://query1.finance.yahoo.com/v7/finance/chart/%s?interval=%s&range=%s",
                                       URLEncoder.encode(ticker, StandardCharsets.UTF_8), interval, range));
    HttpRequest httpRequest = HttpRequest.newBuilder()
                                         .uri(uri)
                                         .timeout(Duration.ofSeconds(5))
                                         .GET()
                                         .build();

    // transform data
    try {
      logger.debug("Query: {}", uri);
      final HttpClient httpClient = HttpClient.newHttpClient();
      final HttpResponse<String> httpResponse = httpClient.send(httpRequest, BodyHandlers.ofString());
      logger.debug("Response:" + httpResponse);
      String body = httpResponse.body();
      logger.debug("Response Body: {}", body);
      if (StringUtils.isBlank(body)) {
        logger.error("Fetched {} ticker. Body is empty. {}", body);
        return Collections.emptyList();
      }

      YahooChartMessage chartMessage = new Gson().fromJson(body, YahooChartMessage.class);
      List<DailyTicker> dailyTickers = new ArrayList<>();
      logger.debug("Chart : {}", chartMessage);
      if (chartMessage.getChart()
                      .getError() != null) {
        logger.error("{} ticker has an error. {}", ticker, chartMessage.getChart()
                                                                       .getError());
        return Collections.emptyList();
      }
      chartMessage.getChart()
                  .getResult()
                  .forEach(result -> {
                    List<Quote> quoteList = result.getIndicators()
                                                  .getQuote();
                    if (quoteList.size() <= 0) {
                      logger.error("{} ticker quote list is empty", ticker);
                      return;
                    }

                    Quote quote = quoteList.get(0);
                    if (quote == null || result.getTimestamp() == null) {
                      logger.error("{} ticker quote or timestamp is empty", ticker);
                      return;
                    }
                    for (int i = 0; i < result.getTimestamp()
                                              .size(); i++) {
                      final DailyTicker dt = new DailyTicker(ticker);
                      final Integer timestamp = result.getTimestamp()
                                                      .get(i);
                      dt.setCurrentDateTime(Utils.getInstantAtTime(Instant.ofEpochSecond(timestamp), Utils.END_OF_MARKET));
                      dt.setStartPrice(quote.getOpen()
                                            .get(i));
                      dt.setEndPrice(quote.getClose()
                                          .get(i));
                      dt.setHighPrice(quote.getHigh()
                                           .get(i));
                      dt.setLowPrice(quote.getLow()
                                          .get(i));
                      dt.setVolume(quote.getVolume()
                                        .get(i));
                      dailyTickers.add(dt);
                    }
                  });
      logger.debug("Loaded tickers: {}", dailyTickers);
      return dailyTickers;
    } catch (InterruptedException | IOException e) {
      logger.error("Error while fetching stock data for {}", ticker);
      logger.catching(e);
    }

    return Collections.emptyList();
  }

  @Override
  public Method getMethod() {
    logger.traceEntry("Entering getMethod");
    return Method.ALL;
  }
}
