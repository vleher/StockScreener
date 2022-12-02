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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class AccuracyData implements BlackBoxable {

  private String ticker;
  private Method method;
  private Double meanAbsoluteError;
  private Double meanSquaredError;
  private Double customError;
  private Double daysHigher;

  public AccuracyData(String ticker, Method method) {
    this.ticker = ticker;
    this.method = method;
  }

  public AccuracyData() {

  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.ofNullable(getTicker()), Optional.ofNullable(getMethod()));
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

  public void setMethod(Method method) {
    this.method = method;
  }

  public Double getCustomError() {
    return customError;
  }

  public void setCustomError(Double customError) {
    this.customError = customError;
  }

  public Double getDaysHigher() {
    return daysHigher;
  }

  public void setDaysHigher(Double daysHigher) {
    this.daysHigher = daysHigher;
  }

  public Double getMeanAbsoluteError() {
    return meanAbsoluteError;
  }

  public void setMeanAbsoluteError(Double meanAbsoluteError) {
    this.meanAbsoluteError = meanAbsoluteError;
  }

  public Double getMeanSquaredError() {
    return meanSquaredError;
  }

  public void setMeanSquaredError(Double meanSquaredError) {
    this.meanSquaredError = meanSquaredError;
  }
}
