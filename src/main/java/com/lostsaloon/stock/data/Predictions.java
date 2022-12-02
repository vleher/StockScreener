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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Predictions implements BlackBoxable {
  List<PredictionChart> predictionCharts = new ArrayList<>();
  Map<Method, Double> maeAverage = new HashMap<>();
  Map<Method, Double> mseAverage = new HashMap<>();
  Map<Method, Double> cueAverage = new HashMap<>();
  Map<Method, Double> daysAboveAverage = new HashMap<>();

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.of("AllPrediction"));
  }

  public Map<Method, Double> getCueAverage() {
    return cueAverage;
  }

  public void setCueAverage(Map<Method, Double> cueAverage) {
    this.cueAverage = cueAverage;
  }

  public Map<Method, Double> getDaysAboveAverage() {
    return daysAboveAverage;
  }

  public void setDaysAboveAverage(Map<Method, Double> daysAboveAverage) {
    this.daysAboveAverage = daysAboveAverage;
  }

  public Map<Method, Double> getMaeAverage() {
    return maeAverage;
  }

  public void setMaeAverage(Map<Method, Double> maeAverage) {
    this.maeAverage = maeAverage;
  }

  public Map<Method, Double> getMseAverage() {
    return mseAverage;
  }

  public void setMseAverage(Map<Method, Double> mseAverage) {
    this.mseAverage = mseAverage;
  }

  public List<PredictionChart> getPredictionCharts() {
    return predictionCharts;
  }

  public void setPredictionCharts(List<PredictionChart> predictionCharts) {
    this.predictionCharts = predictionCharts;
  }
}
