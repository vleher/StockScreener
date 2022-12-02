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
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class ANNResult implements BlackBoxable {
  private String ticker;
  private LocalDate localDate;
  private Double predicted;
  private Double actual;
  private Double endPriceOne;
  private Double endPriceTwo;
  private Instant tickerLastUpdated;
  private int predictedRank;
  private int actualRank;

  public ANNResult(String ticker, LocalDate localDate, Double predicted, Double actual) {
    this.ticker = ticker;
    this.localDate = localDate;
    this.predicted = predicted;
    this.actual = actual;
  }

  public ANNResult(String ticker, LocalDate localDate) {
    this.ticker = ticker;
    this.localDate = localDate;
  }

  public ANNResult() {

  }

  public Double getActual() {
    return actual;
  }

  public int getActualRank() {
    return actualRank;
  }

  public void setActualRank(int actualRank) {
    this.actualRank = actualRank;
  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.ofNullable(getLocalDate()), Optional.ofNullable(getTicker()));
  }

  public LocalDate getLocalDate() {
    return localDate;
  }

  public String getTicker() {
    return ticker;
  }

  public Double getEndPriceOne() {
    return endPriceOne;
  }

  public void setEndPriceOne(Double endPriceOne) {
    this.endPriceOne = endPriceOne;
  }

  public Double getEndPriceTwo() {
    return endPriceTwo;
  }

  public void setEndPriceTwo(Double endPriceTwo) {
    this.endPriceTwo = endPriceTwo;
  }

  public Double getPredicted() {
    return predicted;
  }

  public int getPredictedRank() {
    return predictedRank;
  }

  public void setPredictedRank(int predictedRank) {
    this.predictedRank = predictedRank;
  }

  public Instant getTickerLastUpdated() {
    return tickerLastUpdated;
  }

  public void setTickerLastUpdated(Instant tickerLastUpdated) {
    this.tickerLastUpdated = tickerLastUpdated;
  }

  @Override
  public String toString() {
    return "ANNResult{" + "ticker='" + ticker + '\'' + ", localDate=" + localDate + ", predicted=" + predicted + ", actual="
        + actual + ", endPriceOne=" + endPriceOne + ", endPriceTwo=" + endPriceTwo + ", tickerLastUpdated=" + tickerLastUpdated
        + '}';
  }
}
