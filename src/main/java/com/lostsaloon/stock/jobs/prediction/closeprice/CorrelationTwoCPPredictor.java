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

import com.lostsaloon.stock.data.DailyTicker;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CorrelationTwoCPPredictor extends BaseClosePricePredictor {
  private static final Double CORRECTION_FACTOR = 0.33;
  private final Logger logger = LogManager.getLogger();

  protected CorrelationTwoCPPredictor(String ticker) {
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
    return 0.75;
  }

  @Override
  protected void updateRelatedTickerData(String ticker, Pair<String, String> pair, double correlation) {
    // no implemention
  }

  protected double predictClosePriceFromPairs(LocalDate predictionDate, int daysForMultiplier,
      List<Pair<String, String>> pairsFound, List<DailyTicker> rightTickers) {
    double predictedClosePrice = pairsFound.stream()
                                           .map(pair -> {
                                             double pcp = predictClosePrice(pair, predictionDate, daysForMultiplier, rightTickers);
                                             logger.debug("{} predicted {} for {}", pair, pcp, predictionDate);
                                             return pcp;
                                           })
                                           .sorted(Comparator.reverseOrder())
                                           .limit(10)
                                           .mapToDouble(Double::doubleValue)
                                           .average()
                                           .orElse(0.0);
    return predictedClosePrice;
  }

  @Override
  protected double applyTickerCorrection(double predictedClosePrice, LocalDate predictionDate) {
    return predictedClosePrice;
  }

  @Override
  public Method getMethod() {
    return Method.CORRELATION2;
  }
}
