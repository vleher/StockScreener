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

package com.lostsaloon.stock.data;

import com.dydabo.blackbox.BlackBoxable;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class TickerAnalysis implements BlackBoxable {
  private String ticker;
  private Instant predictionDate;
  private Double percentChange;
  private Properties metrics = new Properties();

  public TickerAnalysis(String ticker, Instant predictionDate) {
    this.ticker = ticker;
    this.predictionDate = predictionDate;
  }

  public TickerAnalysis() {
  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.ofNullable(getTicker()), Optional.ofNullable(getPredictionDate()));
  }

  public String getTicker() {
    return ticker;
  }

  public void setTicker(String ticker) {
    this.ticker = ticker;
  }

  public Instant getPredictionDate() {
    return predictionDate;
  }

  public void setPredictionDate(Instant predictionDate) {
    this.predictionDate = predictionDate;
  }

  public Properties getMetrics() {
    return metrics;
  }

  public void setMetrics(Properties metrics) {
    this.metrics = metrics;
  }

  public Double getPercentChange() {
    return percentChange;
  }

  public void setPercentChange(Double percentChange) {
    this.percentChange = percentChange;
  }
}
