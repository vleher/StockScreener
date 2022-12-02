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

import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.utils.Utils;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CorrelationThreeCPPredictor extends ClosePricePredictor {
  private final Logger logger = LogManager.getLogger();

  protected CorrelationThreeCPPredictor(String ticker) {
    super(ticker);
  }

  @Override
  public Method getMethod() {
    return Method.CORRELATION3;
  }

  @Override
  protected Optional<PredictedTicker> predictClosePrice(String ticker, LocalDate predictionDate)
      throws ConfigurationException, StockApplicationException, BlackBoxException {
    logger.traceEntry("Entering predictClosePrice");
    double multiFactor = 0.1;
    Optional<Double> previousPrice = getLastKnownClosePrice(ticker, Utils.getInstantAtTime(predictionDate.minusDays(1),
                                                                                           Utils.END_OF_MARKET));
    if (previousPrice.isEmpty()) {
      return Optional.empty();
    }
    double predictedClosePrice = previousPrice.orElse(0.0);
    // calculate bollinger band with 20 days and 2 multiplier
    List<DailyTicker> dailyTickersTwenty = getDailyTickers(ticker, predictionDate.minusDays(1), 20);
    TickerMetrics bbTwenty = new TickerMetrics(ticker, dailyTickersTwenty);
    // calculate bollinger band with 10 days and 2 multiplier
    List<DailyTicker> dailyTickersTen = getDailyTickers(ticker, predictionDate.minusDays(1), 10);
    TickerMetrics bbTen = new TickerMetrics(ticker, dailyTickersTen);
    // calculate bollinger band with 5 days and 2 multiplier
    List<DailyTicker> dailyTickersFive = getDailyTickers(ticker, predictionDate.minusDays(1), 5);
    TickerMetrics bbFive = new TickerMetrics(ticker, dailyTickersFive);

    final double upperBandAvg = (bbTwenty.getUpperBand() + bbTen.getUpperBand() + bbFive.getUpperBand()) / 3;
    final double p = upperBandAvg / bbFive.getUpperBand();
    if (p < 0.90 || p > 1.15) {
      logger.debug("{} ({}) : upper band outside range : {}", ticker, predictionDate, p);
      return createPredictedTicker(ticker, predictionDate, predictedClosePrice, Collections.emptySet());
    }

    final double percentDiff = (bbFive.getUpperBand() - bbTwenty.getUpperBand()) / bbFive.getUpperBand();
    if (percentDiff > 0.12) {
      logger.debug("{} ({}): upper band percentdiff is out of range : {} < {} : {}", ticker, predictionDate, bbFive.getUpperBand(),
                   bbTwenty.getUpperBand(), percentDiff);
      return createPredictedTicker(ticker, predictionDate, predictedClosePrice, Collections.emptySet());
    }

    List<DailyTicker> prevDTFive = getDailyTickers(ticker, predictionDate.minusDays(1), 6);
    if (prevDTFive.size() > 0) {
      // remove the last value...
      prevDTFive.remove(prevDTFive.size() - 1);
    }
    TickerMetrics prevFiveTwo = new TickerMetrics(ticker, prevDTFive);
    if (bbFive.getUpperBand() - prevFiveTwo.getUpperBand() < -0.1) {
      logger.debug("{} ({}): previous BB5 is greater than current BB5: {} > {}", ticker, predictionDate, prevFiveTwo.getUpperBand(),
                   bbFive.getUpperBand());
      return createPredictedTicker(ticker, predictionDate, predictedClosePrice, Collections.emptySet());
    }

    final double w =
        ((bbFive.getWeightedMovingAverage() + bbTen.getWeightedMovingAverage() + bbTwenty.getWeightedMovingAverage()) / 3)
            / bbTen.getWeightedMovingAverage();
    if (w < 0.95 || w > 1.1) {
      logger.debug("{} ({}): WMA is out of range : {}", ticker, predictionDate, w);
      return createPredictedTicker(ticker, predictionDate, predictedClosePrice, Collections.emptySet());
    }

    if (bbFive.getWeightedMovingAverage() < prevFiveTwo.getWeightedMovingAverage()) {
      logger.debug("{} ({}): WMA 5 is less than previous : {} < {}", ticker, predictionDate, bbFive.getWeightedMovingAverage(),
                   prevFiveTwo.getWeightedMovingAverage());
      return createPredictedTicker(ticker, predictionDate, predictedClosePrice, Collections.emptySet());
    }

    double momentumSum = bbFive.getEndPriceMomentum() + bbTen.getEndPriceMomentum() + bbTwenty.getEndPriceMomentum();
    if (momentumSum < 0.9 || momentumSum > 5.00) {
      logger.debug("{} ({}): the momentum squeeze is not in range: {}, {}, {}", ticker, predictionDate,
                   bbFive.getEndPriceMomentum(), bbTen.getEndPriceMomentum(), bbTwenty.getEndPriceMomentum());
      return createPredictedTicker(ticker, predictionDate, predictedClosePrice, Collections.emptySet());
    }

    if (bbFive.getUpperBand() > bbTen.getUpperBand()) {
      multiFactor += 0.05;
    }
    if (bbTen.getUpperBand() > bbTwenty.getUpperBand()) {
      multiFactor += 0.05;
    }
    if (bbFive.getUpperBand() > bbTwenty.getUpperBand()) {
      multiFactor += 0.05;
    }
    if (bbFive.getWeightedMovingAverage() > bbTen.getWeightedMovingAverage()) {
      logger.debug("{} ({}): WMA 5 is greater than 20 : {} > {}", ticker, predictionDate, bbFive.getWeightedMovingAverage(),
                   bbTen.getWeightedMovingAverage());
      multiFactor += 0.05;
    }
    if (bbTen.getWeightedMovingAverage() > bbTwenty.getWeightedMovingAverage()) {
      logger.debug("{} ({}): WMA 10 is greater than 20 : {} > {}", ticker, predictionDate, bbTen.getWeightedMovingAverage(),
                   bbTwenty.getWeightedMovingAverage());
      multiFactor += 0.05;
    }
    if (bbFive.getWeightedMovingAverage() > bbTwenty.getWeightedMovingAverage()) {
      logger.debug("{} ({}): WMA 5 is greater than 20 : {} > {}", ticker, predictionDate, bbFive.getWeightedMovingAverage(),
                   bbTwenty.getWeightedMovingAverage());
      multiFactor += 0.05;
    }
    if (bbFive.getLowerBand() > bbTwenty.getLowerBand()) {
      logger.debug("{} ({}): Lower band 5 is greater than 20 : {} > {}", ticker, predictionDate, bbFive.getLowerBand(),
                   bbTwenty.getLowerBand());
      multiFactor += 0.05;
    }
    if (bbFive.getEndPriceMomentum() > 0.90 && bbFive.getEndPriceMomentum() < 1.10) {
      logger.debug("{} ({}): Low 5 day momentum {}", ticker, predictionDate, bbFive.getEndPriceMomentum());
      multiFactor += 0.1;
    }
    if (bbTen.getEndPriceMomentum() > 0.90 && bbTen.getEndPriceMomentum() < 1.10) {
      logger.debug("{} ({}): Low 10 day momentum {}", ticker, predictionDate, bbTen.getEndPriceMomentum());
      multiFactor += 0.1;
    }
    if (bbTwenty.getEndPriceMomentum() > 0.90 && bbTwenty.getEndPriceMomentum() < 1.10) {
      logger.debug("{} ({}): Low 20 day momentum {}", ticker, predictionDate, bbTwenty.getEndPriceMomentum());
      multiFactor += 0.1;
    }

    final double csi = (100 - (100 / (1 + bbFive.getWeightedMovingAverage() / bbTwenty.getWeightedMovingAverage()))) / 100;
    predictedClosePrice = predictedClosePrice * Math.max(1.0, (multiFactor + csi));
    logger.debug("Bollinger band found for {} on {} : fact:{} csi:{} {} => {}", ticker, predictionDate, multiFactor, csi,
                 previousPrice.orElse(0.0), predictedClosePrice);
    return createPredictedTicker(ticker, predictionDate, predictedClosePrice, Collections.emptySet());
  }
}
