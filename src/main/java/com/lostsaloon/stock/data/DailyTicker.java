/*
 *  Copyright 2020 viswadas leher <vleher@gmail.com>.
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
import java.util.Objects;
import java.util.Optional;

public class DailyTicker implements BlackBoxable {

  private Instant currentDateTime;
  private String symbol;
  private Double startPrice;
  private Double endPrice;
  private Double highPrice;
  private Double lowPrice;
  private Long volume;
  private Double exDividend;

  public DailyTicker(String symbol, Instant currentDateTime) {
    this.currentDateTime = Objects.requireNonNull(currentDateTime);
    this.symbol = Objects.requireNonNull(symbol);
  }

  public DailyTicker(String symbol) {
    this.symbol = Objects.requireNonNull(symbol);
  }

  public DailyTicker() {
  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.ofNullable(getSymbol()), Optional.ofNullable(getCurrentDateTime()));
  }

  public String getSymbol() {
    return symbol;
  }

  public Instant getCurrentDateTime() {
    return currentDateTime;
  }

  public void setCurrentDateTime(Instant currentDateTime) {
    this.currentDateTime = currentDateTime;
  }

  public void setSymbol(String symbol) {
    this.symbol = symbol;
  }

  public Double getEndPrice() {
    return endPrice;
  }

  public void setEndPrice(Double endPrice) {
    this.endPrice = endPrice;
  }

  public Double getExDividend() {
    return exDividend;
  }

  public void setExDividend(Double exDividend) {
    this.exDividend = exDividend;
  }

  public Double getHighPrice() {
    return highPrice;
  }

  public void setHighPrice(Double highPrice) {
    this.highPrice = highPrice;
  }

  public Double getLowPrice() {
    return lowPrice;
  }

  public void setLowPrice(Double lowPrice) {
    this.lowPrice = lowPrice;
  }

  public Double getStartPrice() {
    return startPrice;
  }

  public void setStartPrice(Double startPrice) {
    this.startPrice = startPrice;
  }

  public Long getVolume() {
    return volume;
  }

  public void setVolume(Long volume) {
    this.volume = volume;
  }

  public String toString() {
    return "DailyTickerImpl{" + "instant=" + currentDateTime + ", symbol='" + symbol + '\'' + ", startPrice=" + startPrice
        + ", endPrice=" + endPrice + ", highPrice=" + highPrice + ", lowPrice=" + lowPrice + ", volume=" + volume + ", exDividend="
        + exDividend + '}';
  }
}
