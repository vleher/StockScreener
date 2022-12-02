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
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.Utils;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.math3.stat.correlation.PearsonsCorrelation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class BaseClosePricePredictor extends ClosePricePredictor {
  private final Logger logger = LogManager.getLogger();

  protected BaseClosePricePredictor(String ticker) {
    super(ticker);
  }

  @Override
  protected Optional<PredictedTicker> predictClosePrice(String ticker, LocalDate predictionDate) {
    logger.traceEntry();
    logger.debug("Predicting ticker {} for {}", ticker, predictionDate);
    List<DailyTicker> rdt = getDailyTickers(ticker, predictionDate.minusDays(1), getCorrelationDataPoints());
    Optional<Double> previousPrice = getLastKnownClosePrice(ticker, Utils.getInstantAtTime(predictionDate.minusDays(1),
                                                                                           Utils.END_OF_MARKET));
    double predictedClosePrice = previousPrice.orElse(0.0);
    final Set<Pair<String, String>> influenced = new TreeSet<>();

    double sum = 0.0;
    for (int i = 2; i <= getDaysForMultiplier(); i++) {
      sum += getPredictedClosePriceByMultiplier(ticker, predictionDate, rdt, predictedClosePrice, influenced, i);
    }

    predictedClosePrice = sum / (getDaysForMultiplier() - 1);
    // Update the prediction ticker
    return createPredictedTicker(ticker, predictionDate, predictedClosePrice, influenced);
  }

  protected abstract int getCorrelationDataPoints();

  protected abstract int getDaysForMultiplier();

  private double getPredictedClosePriceByMultiplier(String ticker, LocalDate predictionDate, List<DailyTicker> rdt,
      double predictedClosePrice, Set<Pair<String, String>> influenced, int daysForMultiplier) {
    List<Pair<String, String>> pairsFound = DatabaseUtils.getRightInPair(ticker)
                                                         .stream()
                                                         .filter(pair -> !pair.getLeft()
                                                                              .equals(pair.getRight()))
                                                         .filter(pair -> {
                                                           LocalDate minusDays = predictionDate.minusDays(daysForMultiplier);
                                                           final List<DailyTicker> ldt = getDailyTickers(pair.getLeft(), minusDays,
                                                                                                         getCorrelationDataPoints());
                                                           double correlation = correlation(ldt, rdt);
                                                           if (correlation > getCorrelationThreshold()) {
                                                             logger.debug("{} on {} [{}] has a correlation of {}", pair,
                                                                          predictionDate, daysForMultiplier, correlation);
                                                             if (predictionDate.isEqual(LocalDate.now())) {
                                                               updateRelatedTickerData(ticker, pair, correlation);
                                                             }
                                                           }
                                                           return correlation > getCorrelationThreshold();
                                                         })
                                                         .collect(Collectors.toList());

    if (pairsFound.isEmpty()) {
      logger.debug("No pair found for {} on {}", ticker, predictionDate);
    } else {
      logger.debug("Found pair with correlation for ticker {} on {} : {} [{}]", ticker, predictionDate, pairsFound.size(),
                   daysForMultiplier);
      List<DailyTicker> rightTickers = getDailyTickers(ticker, predictionDate.minusDays(1), daysForMultiplier);
      predictedClosePrice = predictClosePriceFromPairs(predictionDate, daysForMultiplier, pairsFound, rightTickers);
      predictedClosePrice = applyTickerCorrection(predictedClosePrice, predictionDate);
      influenced.addAll(new HashSet<>(pairsFound));
    }
    return predictedClosePrice;
  }

  private double correlation(List<DailyTicker> leftTickerList, List<DailyTicker> rightTickerList) {
    logger.traceEntry("calculating pearson coefficient ....");
    final Double[] xArray = leftTickerList.stream()
                                          .map(DailyTicker::getEndPrice)
                                          .toArray(Double[]::new);
    final Double[] yArray = rightTickerList.stream()
                                           .map(DailyTicker::getEndPrice)
                                           .toArray(Double[]::new);
    if (xArray.length != yArray.length || xArray.length < 3) {
      return 0.0;
    }
    PearsonsCorrelation pearsonsCorrelation = new PearsonsCorrelation();
    double correlation = pearsonsCorrelation.correlation(ArrayUtils.toPrimitive(xArray), ArrayUtils.toPrimitive(yArray));
    logger.traceExit("corr :{}", correlation);
    return correlation;
  }

  protected abstract double getCorrelationThreshold();

  protected abstract void updateRelatedTickerData(String ticker, Pair<String, String> pair, double correlation);

  protected double predictClosePriceFromPairs(LocalDate predictionDate, int daysForMultiplier,
      List<Pair<String, String>> pairsFound, List<DailyTicker> rightTickers) {
    double predictedClosePrice = pairsFound.stream()
                                           .mapToDouble(pair -> {
                                             double pcp = predictClosePrice(pair, predictionDate, daysForMultiplier, rightTickers);
                                             logger.debug("{} predicted {} for {}", pair, pcp, predictionDate);
                                             return pcp;
                                           })
                                           .average()
                                           .orElse(0.0);
    return predictedClosePrice;
  }

  protected abstract double applyTickerCorrection(double predictedClosePrice, LocalDate predictionDate);

  protected double predictClosePrice(Pair<String, String> pair, LocalDate endDate, int multiplierDays,
      List<DailyTicker> rightDailyTickers) {
    List<DailyTicker> leftDailyTickers = getDailyTickers(pair.getLeft(), endDate.minusDays(1), multiplierDays);
    double leftSum = leftDailyTickers.stream()
                                     .filter(dailyTicker -> dailyTicker.getEndPrice() != null)
                                     .mapToDouble(DailyTicker::getEndPrice)
                                     .sum();
    double rightSum = rightDailyTickers.stream()
                                       .filter(dailyTicker -> dailyTicker.getEndPrice() != null)
                                       .mapToDouble(DailyTicker::getEndPrice)
                                       .sum();

    if (rightSum > 0.0 && leftSum > 0.0) {
      final Double lastKnownPrice = leftDailyTickers.get(leftDailyTickers.size() - 1)
                                                    .getEndPrice();
      double newPredictClose = lastKnownPrice * rightSum / leftSum;
      logger.debug("{} on {} [{}] => {}/{} * {} => {}", pair, endDate, multiplierDays, rightSum, leftSum, lastKnownPrice,
                   newPredictClose);

      return newPredictClose;
    }

    return 0.0;
  }
}
