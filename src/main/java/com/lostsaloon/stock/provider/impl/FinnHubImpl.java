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

package com.lostsaloon.stock.provider.impl;

import com.lostsaloon.stock.provider.FinnHub;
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
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class FinnHubImpl implements FinnHub {

  private final Logger logger = LogManager.getLogger();

  private final String authKey;

  public FinnHubImpl(String authKey) {
    this.authKey = authKey;
  }

  @Override
  public String getStockCandleData(String symbol, Instant fromDate, Instant toDate, String resolution) {
    // create URL
    HttpClient httpClient = HttpClient.newHttpClient();
    URI uri = URI.create(String.format("https://finnhub.io/api/v1/stock/candle?symbol=%s&resolution=%s&from=%s&to=%s&token=%s",
                                       URLEncoder.encode(symbol, StandardCharsets.UTF_8), resolution, fromDate.getEpochSecond(),
                                       toDate.getEpochSecond(), authKey));
    HttpRequest httpRequest = HttpRequest.newBuilder()
                                         .uri(uri)
                                         .timeout(Duration.ofSeconds(5))
                                         .GET()
                                         .build();

    // transform data
    try {
      logger.debug("Query: {}", uri);
      final HttpResponse<String> httpResponse = httpClient.send(httpRequest, BodyHandlers.ofString());
      logger.debug("Response Body:" + httpResponse);
      return httpResponse.body();
    } catch (InterruptedException | IOException e) {
      logger.error("Error while fetching stock data for {}", symbol);
      logger.catching(e);
    }
    return null;
  }

  @Override
  public String getStockSymbolList(String exchange, String mic) {
    HttpClient httpClient = HttpClient.newHttpClient();
    URI uri = URI.create(
        String.format("https://finnhub.io/api/v1/stock/symbol?exchange=%s&mic=%s&token=%s", exchange, mic, authKey));
    HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                                         .timeout(Duration.ofSeconds(10))
                                         .GET()
                                         .build();
    try {
      logger.debug("Query: {}", uri);
      HttpResponse<String> httpResponse = httpClient.send(httpRequest, BodyHandlers.ofString());
      String body = httpResponse.body();
      logger.debug("Response: {}", body);
      return body;
    } catch (IOException | InterruptedException e) {
      logger.catching(e);
    }

    return "[]";
  }
}
