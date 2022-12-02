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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lostsaloon.stock.provider.AlphaVantage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Objects;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class AlphaVantageImpl implements AlphaVantage {

  private final Logger logger = LogManager.getLogger();

  private final String authKey;
  private final String outputSize;

  public AlphaVantageImpl(String authKey) {
    this(authKey, "compact");
  }

  public AlphaVantageImpl(String authKey, String outputSize) {
    this.authKey = Objects.requireNonNull(authKey);
    this.outputSize = Objects.requireNonNull(outputSize);
  }

  @Override
  public JsonObject getTimeSeriesDaily(String symbol) {
    // create URL
    HttpClient httpClient = HttpClient.newHttpClient();
    URI uri = URI.create(
        String.format("https://www.alphavantage.co/query?function=TIME_SERIES_DAILY&symbol=%s&outputsize=%s&apikey=%s", symbol,
                      getOutputSize(), authKey));
    HttpRequest httpRequest = HttpRequest.newBuilder()
                                         .uri(uri)
                                         .timeout(Duration.ofSeconds(10))
                                         .GET()
                                         .build();

    // transform data
    try {
      logger.debug("Query: {}", uri);
      final HttpResponse<String> body = httpClient.send(httpRequest, BodyHandlers.ofString());
      logger.debug("Response Body:" + body);
      return JsonParser.parseString(body.body())
                       .getAsJsonObject();
    } catch (InterruptedException | IOException e) {
      logger.catching(e);
    }
    return new JsonObject();
  }

  public String getOutputSize() {
    return outputSize;
  }
}
