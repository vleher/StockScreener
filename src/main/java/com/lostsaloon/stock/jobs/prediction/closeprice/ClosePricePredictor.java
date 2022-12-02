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

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.jobs.Predictor;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class ClosePricePredictor extends AbstractJob implements Predictor {

  private final Logger logger = LogManager.getLogger();

  protected ClosePricePredictor(String ticker) {
    setTicker(ticker);
  }

  public static ClosePricePredictor getJob(String ticker, Method method) {
    switch (method) {
      case PREVIOUS_DAY:
        return new PreviousDayCPPredictor(ticker);
      case CORRELATION:
        return new CorrelationOneCPPredictor(ticker);
      case CORRELATION2:
        return new CorrelationTwoCPPredictor(ticker);
      case CORRELATION3:
        return new CorrelationThreeCPPredictor(ticker);
    }
    return null;
  }

  @Override
  public String call() {
    logger.traceEntry("Starting {} Prediction Job", getMethod());
    try {
      final long startTime = System.nanoTime();
      String ticker = getTicker();
      if (StringUtils.isNotBlank(ticker)) {
        logger.debug("Computing close price {} predictions for {}", getMethod(), ticker);
        boolean updated = predictClosePrice(ticker);
        if (updated) {
          DatabaseUtils.<JobUpdateStatus>getDatabaseBlackBox().update(
              new JobUpdateStatus(ticker, getAction(), getMethod(), Instant.now()));
        }
        final long endTime = System.nanoTime();
        logger.info("Updated {} predictions for {} in {} secs", getMethod(), ticker, (endTime - startTime) / 1e9);
      } else {
        logger.info("No ticker to predict");
      }
    } catch (Exception e) {
      logger.catching(e);
    }
    logger.traceExit("Finished {} Prediction Job", getMethod());
    getCompletableFuture().complete(getName());
    return getName();
  }

  protected boolean predictClosePrice(String ticker) throws ConfigurationException, StockApplicationException {
    logger.traceEntry("predicting close price for {}", ticker);
    AtomicBoolean updated = new AtomicBoolean(false);
    LocalDate now = LocalDate.now();
    BlackBox<PredictedTicker> blackBox = DatabaseUtils.getDatabaseBlackBox();

    LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
    LocalDate endDate = now.plusDays(StockAppConstants.DAYS_TO_PREDICT_AFTER);
    startDate.datesUntil(endDate)
             .forEach(localDate -> {
               if (localDate.getDayOfWeek()
                            .equals(DayOfWeek.SUNDAY) || localDate.getDayOfWeek()
                                                                  .equals(DayOfWeek.SATURDAY)) {
                 return;
               }
               try {
                 if (StockAppConstants.USE_EXISTING_PREDICTION_DATA && isPredictionUpToDate(ticker, localDate)) {
                   return;
                 }
                 Optional<PredictedTicker> predictedTicker = predictClosePrice(ticker, localDate);
                 if (predictedTicker.isPresent()) {
                   PredictedTicker newRow = predictedTicker.get();
                   newRow.setMethod(getMethod());
                   blackBox.update(newRow);
                   updated.set(true);
                   logger.debug("updating {} prediction for {} on {} : {} => {}", getMethod(), ticker, localDate,
                                newRow.getActualClosePrice(), newRow.getPredictedClosePrice());
                 } else {
                   logger.info("No predicted ticker for {} on {}", ticker, localDate);
                 }
               } catch (ConfigurationException | StockApplicationException | BlackBoxException e) {
                 logger.catching(e);
               }
             });
    return updated.get();
  }

  @Override
  public Action getAction() {
    return Action.CP_PREDICTION;
  }

  protected boolean isPredictionUpToDate(String ticker, LocalDate localDate) {
    final LocalDate now = LocalDate.now();
    if (localDate.isBefore(now)) {
      List<PredictedTicker> predictedTickers = fetchPredictedTicker(
          new PredictedTicker(ticker, getMethod(), Utils.getInstantAtTime(localDate, Utils.MIDNIGHT)));

      if (predictedTickers.isEmpty()) {
        return false;
      }

      PredictedTicker predictedTicker = predictedTickers.get(0);
      return Duration.between(predictedTicker.getPredictedDate(), Instant.now())
                     .toDays() > StockAppConstants.DAYS_TO_PREDICT_AFTER;
    }
    return false;
  }

  protected abstract Optional<PredictedTicker> predictClosePrice(String ticker, LocalDate predictionDate)
      throws ConfigurationException, StockApplicationException, BlackBoxException;

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_PREDICTION;
  }

  protected Optional<PredictedTicker> createPredictedTicker(String ticker, LocalDate predictionDate, double predictedClosePrice,
      Set<Pair<String, String>> influenced) {
    PredictedTicker predictedTicker = new PredictedTicker(ticker, getMethod(),
                                                          Utils.getInstantAtTime(predictionDate, Utils.MIDNIGHT));
    predictedTicker.setComputedDate(Instant.now());

    logger.debug("{} on {} influenced by {}", ticker, predictionDate, influenced);
    Optional<DailyTicker> todayTicker = fetchDailyTicker(ticker, predictionDate);
    final Optional<Double> actualClosePrice = todayTicker.map(DailyTicker::getEndPrice);
    actualClosePrice.ifPresent(predictedTicker::setActualClosePrice);
    predictedTicker.setPredictedClosePrice(predictedClosePrice);
    return Optional.of(predictedTicker);
  }

  protected Optional<Double> getLastKnownClosePrice(String ticker, Instant localDate) {
    return getLastKnownClosePrice(ticker, localDate, 0);
  }

  private Optional<Double> getLastKnownClosePrice(String ticker, Instant localDate, int days) {
    logger.traceEntry("getting last known actual close price for {} on {}", ticker, localDate);

    if (days > 10) {
      return Optional.empty();
    }

    // Get the actual close price on the predicted date
    Optional<DailyTicker> dailyTicker = fetchDailyTicker(ticker, LocalDate.ofInstant(localDate, ZoneOffset.UTC));
    return dailyTicker.map(DailyTicker::getEndPrice)
                      .or(() -> getLastKnownClosePrice(ticker, localDate.minus(1, ChronoUnit.DAYS), days + 1));
  }

  protected Optional<PredictedTicker> getLastKnownPredictedTicker(String ticker, LocalDate localDate, int maxDays) {
    logger.traceEntry("getting last known predicted ticker for {} on {}", ticker, localDate);

    for (int i = 0; i < maxDays; i++) {
      final PredictedTicker query = new PredictedTicker(ticker, getMethod(),
                                                        Utils.getInstantAtTime(localDate.minusDays(i), Utils.MIDNIGHT));
      List<PredictedTicker> predictedTickers = fetchPredictedTicker(query);
      if (predictedTickers.size() > 0) {
        PredictedTicker pt = predictedTickers.get(0);
        if (pt.getActualClosePrice() != null && pt.getPredictedClosePrice() != null) {
          logger.debug("found predicted ticker {} for ticker {} on {}", pt, ticker, localDate);
          return Optional.of(pt);
        }
      }
    }
    logger.info("No predicted ticker found for {} on {}", ticker, localDate);
    return Optional.empty();
  }
}
