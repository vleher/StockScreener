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

package com.lostsaloon.stock.jobs.prediction.closeprice;

import com.lostsaloon.stock.data.PredictedTicker;
import java.time.LocalDate;
import java.util.Optional;
import org.apache.commons.lang3.tuple.Pair;

public class CorrelationOneCPPredictor extends BaseClosePricePredictor {

  private static final Double CORRECTION_FACTOR = 0.33;

  public CorrelationOneCPPredictor(String ticker) {
    super(ticker);
  }

  @Override
  protected int getCorrelationDataPoints() {
    return 5;
  }

  @Override
  protected int getDaysForMultiplier() {
    return 3;
  }

  @Override
  protected double getCorrelationThreshold() {
    return 0.25;
  }

  @Override
  protected void updateRelatedTickerData(String ticker, Pair<String, String> pair, double correlation) {
    //no implementation
  }

  @Override
  protected double applyTickerCorrection(double predictedClosePrice, LocalDate predictionDate) {
    Optional<PredictedTicker> predictedTicker = getLastKnownPredictedTicker(getTicker(), predictionDate.minusDays(1), 30);
    if (predictedTicker.isPresent()) {
      PredictedTicker pt = predictedTicker.get();
      return predictedClosePrice + (pt.getActualClosePrice() * CORRECTION_FACTOR) - (pt.getPredictedClosePrice()
          * CORRECTION_FACTOR);
    }
    return predictedClosePrice;
  }

  @Override
  public Method getMethod() {
    return Method.CORRELATION;
  }
}
