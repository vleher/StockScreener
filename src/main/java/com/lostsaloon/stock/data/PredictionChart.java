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
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PredictionChart implements BlackBoxable {
  private String symbol;
  private List<String> labels = new ArrayList<>();
  private List<List<Double>> data = new ArrayList<>();
  private Map<Method, Double> mae = new HashMap<>();
  private Map<Method, Double> mse = new HashMap<>();
  private Map<Method, Double> cue = new HashMap<>();
  private Map<Method, Double> daysAbove = new HashMap<>();
  private Map<Method, Double> dollarReturn = new HashMap<>();
  private Map<Method, Double> percentReturn = new HashMap<>();
  private Map<Method, Double> amountToInvest = new HashMap<>();
  private Instant generatedTime;

  public PredictionChart(String symbol) {
    this.symbol = symbol;
  }

  public Map<Method, Double> getAmountToInvest() {
    return amountToInvest;
  }

  public void setAmountToInvest(Map<Method, Double> amountToInvest) {
    this.amountToInvest = amountToInvest;
  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Collections.singletonList(Optional.ofNullable(symbol));
  }

  public Map<Method, Double> getCue() {
    return cue;
  }

  public void setCue(Map<Method, Double> cue) {
    this.cue = cue;
  }

  public List<List<Double>> getData() {
    return data;
  }

  public void setData(List<List<Double>> data) {
    this.data = data;
  }

  public Map<Method, Double> getDaysAbove() {
    return daysAbove;
  }

  public void setDaysAbove(Map<Method, Double> daysAbove) {
    this.daysAbove = daysAbove;
  }

  public Map<Method, Double> getDollarReturn() {
    return dollarReturn;
  }

  public void setDollarReturn(Map<Method, Double> dollarReturn) {
    this.dollarReturn = dollarReturn;
  }

  public Instant getGeneratedTime() {
    return generatedTime;
  }

  public void setGeneratedTime(Instant generatedTime) {
    this.generatedTime = generatedTime;
  }

  public List<String> getLabels() {
    return labels;
  }

  public void setLabels(List<String> labels) {
    this.labels = labels;
  }

  public Map<Method, Double> getMae() {
    return mae;
  }

  public void setMae(Map<Method, Double> mae) {
    this.mae = mae;
  }

  public Map<Method, Double> getMse() {
    return mse;
  }

  public void setMse(Map<Method, Double> mse) {
    this.mse = mse;
  }

  public Map<Method, Double> getPercentReturn() {
    return percentReturn;
  }

  public void setPercentReturn(Map<Method, Double> percentReturn) {
    this.percentReturn = percentReturn;
  }

  public String getSymbol() {
    return symbol;
  }

  public void setSymbol(String symbol) {
    this.symbol = symbol;
  }

  @Override
  public String toString() {
    return "PredictionChart{" + "symbol='" + symbol + '\'' + ", labels=" + labels + ", data=" + data + ", mae=" + mae + ", mse="
        + mse + ", cue=" + cue + ", daysAbove=" + daysAbove + ", dollarReturn=" + dollarReturn + ", percentReturn=" + percentReturn
        + ", amountToInvest=" + amountToInvest + ", generatedTime=" + generatedTime + '}';
  }
}
