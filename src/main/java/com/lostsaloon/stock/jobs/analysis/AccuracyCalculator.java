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

package com.lostsaloon.stock.jobs.analysis;

import com.dydabo.blackbox.BlackBox;
import com.lostsaloon.stock.data.AccuracyData;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class AccuracyCalculator extends AbstractJob {

  private final Logger logger = LogManager.getLogger();

  protected AccuracyCalculator(String ticker) {
    setTicker(ticker);
  }

  public static AccuracyCalculator getJob(String ticker, Method methodName) {
    switch (methodName) {
      case PREVIOUS_DAY:
        return new PreviousDayAccuracyCalculator(ticker);
      case CORRELATION:
        return new CorrelationOneAccuracyCalculator(ticker);
      case CORRELATION2:
        return new CorrelationTwoAccuracyCalculator(ticker);
      case CORRELATION3:
        return new CorrelationThreeAccuracyCalculator(ticker);
    }
    return null;
  }

  @Override
  public String call() {
    logger.traceEntry("Starting Accuracy Analyzer");
    try {
      final long startTime = System.nanoTime();
      String ticker = getTicker();
      if (StringUtils.isNotBlank(ticker)) {
        logger.debug("Calculating {} accuracy of {}", getMethod(), ticker);
        Optional<AccuracyData> accuracyData = analyzeAccuracy(ticker);
        if (accuracyData.isPresent()) {
          BlackBox<AccuracyData> accBlackbox = DatabaseUtils.getDatabaseBlackBox();
          accBlackbox.update(accuracyData.get());
        }
        final BlackBox<JobUpdateStatus> statusBlackBox = DatabaseUtils.getDatabaseBlackBox();
        final JobUpdateStatus updateStatus = new JobUpdateStatus(ticker, getAction(), getMethod(), Instant.now());
        statusBlackBox.update(updateStatus);
        final long endTime = System.nanoTime();
        logger.info("Updated {} accuracy analysis for {} in {} secs", getMethod(), ticker, (endTime - startTime) / 1e9);
      } else {
        logger.info("No ticker to analyze for {} accuracy", getMethod());
      }
    } catch (Exception e) {
      logger.catching(e);
    }
    logger.traceExit("Finished Accuracy Analyzer");
    getCompletableFuture().complete(getName());
    return getName();
  }

  private Optional<AccuracyData> analyzeAccuracy(String ticker) {
    logger.traceEntry("analyzing accuracy for {}", ticker);
    // get all predicted values for ticker ...
    LocalDate now = LocalDate.now();
    LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
    LocalDate endDate = now.plusDays(StockAppConstants.DAYS_TO_PREDICT_AFTER);

    final List<PredictedTicker> queryList = new ArrayList<>();
    startDate.datesUntil(endDate)
             .forEach(localDate -> {
               final PredictedTicker predictedTicker = new PredictedTicker(ticker, getMethod(),
                                                                           Utils.getInstantAtTime(localDate, Utils.MIDNIGHT));
               queryList.add(predictedTicker);
             });

    final List<PredictedTicker> results = fetchPredictedTicker(queryList);
    if (!results.isEmpty()) {
      AccuracyData newRow = new AccuracyData(ticker, getMethod());
      Double meanAbsoluteError = calculateMeanAbsoluteError(results);
      newRow.setMeanAbsoluteError(meanAbsoluteError);
      Double meanSquaredError = calculateMeanSquaredError(results);
      newRow.setMeanSquaredError(meanSquaredError);
      newRow.setCustomError(calculateCustomError(results));
      Double daysHigher = calculateDaysHigher(results);
      newRow.setDaysHigher(daysHigher);
      logger.debug("Accuracy for {} is MAE:{} MSE:{} Ratio:{}", ticker, meanAbsoluteError, meanSquaredError, daysHigher);
      return Optional.of(newRow);
    } else {
      logger.debug("No predicted tickers for {} to calculate accuracy", ticker);
    }
    return Optional.empty();
  }

  @Override
  public Action getAction() {
    return Action.ACCURACY;
  }

  protected Double calculateMeanAbsoluteError(List<PredictedTicker> results) {
    OptionalDouble average = results.stream()
                                    .filter(pt -> pt.getActualClosePrice() != null && pt.getPredictedClosePrice() != null
                                        && pt.getActualClosePrice() > 0.0 && pt.getPredictedClosePrice() > 0.0)
                                    .mapToDouble(pt -> Math.abs((pt.getActualClosePrice() - pt.getPredictedClosePrice()))
                                        / pt.getActualClosePrice())
                                    .sorted()
                                    .average();
    return average.orElse(0.0);
  }

  protected Double calculateMeanSquaredError(List<PredictedTicker> results) {
    OptionalDouble average = results.stream()
                                    .filter(pt -> pt.getActualClosePrice() != null && pt.getPredictedClosePrice() != null
                                        && pt.getActualClosePrice() > 0.0 && pt.getPredictedClosePrice() > 0.0)
                                    .mapToDouble(pt -> {
                                      double diff = pt.getActualClosePrice() - pt.getPredictedClosePrice();
                                      return (diff * diff) / pt.getActualClosePrice();
                                    })
                                    .sorted()
                                    .average();
    return average.orElse(0.0);
  }

  protected Double calculateCustomError(List<PredictedTicker> results) {
    PredictedTicker[] rArray = results.toArray(new PredictedTicker[results.size()]);

    int count = 0;
    int total = 0;
    for (int i = 1; i < rArray.length; i++) {
      final Double prevActual = rArray[i - 1].getActualClosePrice();
      final Double prevPred = rArray[i - 1].getPredictedClosePrice();
      final Double actual = rArray[i].getActualClosePrice();
      final Double pred = rArray[i].getPredictedClosePrice();

      if (ObjectUtils.allNotNull(prevActual, prevPred, actual, pred) && actual > 0.0) {
        double actualDiff = actual - prevActual;
        double predDiff = pred - prevPred;
        if (actualDiff > 0.0 && predDiff > 0.0) {
          count++;
        } else if (actualDiff > 0.0 && pred >= actual) {
          count++;
        }
        total++;
      }
    }

    if (total > 0) {
      return ((double) count / (double) total);
    }

    return 0.0;
  }

  protected Double calculateDaysHigher(List<PredictedTicker> results) {
    List<PredictedTicker> sortedResults = results.stream()
                                                 .filter(
                                                     pt -> pt.getActualClosePrice() != null && pt.getPredictedClosePrice() != null)
                                                 .sorted(Comparator.comparing(PredictedTicker::getPredictedDate))
                                                 .collect(Collectors.toList());
    int total = 0;
    int count = 0;
    for (int i = 1; i < sortedResults.size(); i++) {
      PredictedTicker yesterday = sortedResults.get(i - 1);
      PredictedTicker today = sortedResults.get(i);
      final Double a1 = yesterday.getActualClosePrice();
      final Double a2 = today.getActualClosePrice();
      final Double p1 = yesterday.getPredictedClosePrice();
      final Double p2 = today.getPredictedClosePrice();
      logger.debug("{} ({}) predicted on {}:: {} : {}", today.getTicker(), getMethod(), today.getPredictedDate(), (a2 - a1),
                   (p2 - p1));
      if (a2 - a1 > 0.0 && p2 - p1 > 0.0) {
        count++;
      }
      if (a2 - a1 < 0.0 && p2 - p1 < 0.0) {
        count++;
      }
      total++;
    }

    if (total > 0) {
      logger.debug("{} prediction accuracy : {} / {} = {}", getMethod(), count, total, ((double) count) / total);
      return ((double) count) / total;
    }
    return 0.0;
  }

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_ACCURACY;
  }
}
