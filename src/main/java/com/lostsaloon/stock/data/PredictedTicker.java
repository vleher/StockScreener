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
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class PredictedTicker implements BlackBoxable {

  private String ticker;
  private Method method;
  private Instant computedDate;
  private Instant predictedDate;
  private Double lastKnownClosePrice;
  private Double predictedClosePrice;
  private Double actualClosePrice;

  public PredictedTicker(String ticker, Method method, Instant predictedDate) {
    this.ticker = ticker;
    this.method = method;
    this.predictedDate = predictedDate;
  }

  public PredictedTicker() {

  }

  public Double getActualClosePrice() {
    return actualClosePrice;
  }

  public void setActualClosePrice(Double actualClosePrice) {
    this.actualClosePrice = actualClosePrice;
  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.ofNullable(getTicker()), Optional.ofNullable(getMethod()),
                         Optional.ofNullable(getPredictedDate()));
  }

  public String getTicker() {
    return ticker;
  }

  public void setTicker(String ticker) {
    this.ticker = ticker;
  }

  public Method getMethod() {
    return method;
  }

  public Instant getPredictedDate() {
    return predictedDate;
  }

  public void setPredictedDate(Instant predictedDate) {
    this.predictedDate = predictedDate;
  }

  public void setMethod(Method method) {
    this.method = method;
  }

  public Instant getComputedDate() {
    return computedDate;
  }

  public void setComputedDate(Instant computedDate) {
    this.computedDate = computedDate;
  }

  public Double getLastKnownClosePrice() {
    return lastKnownClosePrice;
  }

  public void setLastKnownClosePrice(Double lastKnownClosePrice) {
    this.lastKnownClosePrice = lastKnownClosePrice;
  }

  public Double getPredictedClosePrice() {
    return predictedClosePrice;
  }

  public void setPredictedClosePrice(Double predictedClosePrice) {
    this.predictedClosePrice = predictedClosePrice;
  }

  @Override
  public String toString() {
    return "PredictedTicker{" + "ticker='" + ticker + '\'' + ", method=" + method + ", computedDate=" + computedDate
        + ", predictedDate=" + predictedDate + ", lastKnownClosePrice=" + lastKnownClosePrice + ", predictedClosePrice="
        + predictedClosePrice + ", actualClosePrice=" + actualClosePrice + '}';
  }
}
