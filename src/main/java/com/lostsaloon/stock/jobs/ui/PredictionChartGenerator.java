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

package com.lostsaloon.stock.jobs.ui;

import com.lostsaloon.stock.data.AccuracyData;
import com.lostsaloon.stock.data.AnalyzedData;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.data.PredictionChart;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.sql.Date;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PredictionChartGenerator extends AbstractJob {

  private final Logger logger = LogManager.getLogger();

  public PredictionChartGenerator(String ticker) {
    setTicker(ticker);
  }

  @Override
  public String call() {
    logger.traceEntry("Starting Prediction Chart Generator");
    try {
      final long startTime = System.nanoTime();
      String ticker = getTicker();
      if (StringUtils.isNotBlank(ticker)) {
        logger.debug("Generating prediction chart data for {}", ticker);
        PredictionChart predictionChart = generateChartData(ticker);
        DatabaseUtils.getDatabaseBlackBox()
                     .update(predictionChart);
        DatabaseUtils.getDatabaseBlackBox()
                     .update(new JobUpdateStatus(ticker, getAction(), getMethod(), Instant.now()));
        final long endTime = System.nanoTime();
        logger.info("Generated prediction chart data for {} in {} secs", ticker, (endTime - startTime) / 1e9);
      }
    } catch (Exception e) {
      logger.catching(e);
    }
    logger.traceExit("Finished Prediction Chart Generator");
    getCompletableFuture().complete(getName());
    return getName();
  }

  private PredictionChart generateChartData(String ticker) {
    final Instant daysAgo = Instant.now()
                                   .minus(StockAppConstants.DAYS_TO_PREDICT_BEFORE, ChronoUnit.DAYS);
    final LocalDate now = LocalDate.now();
    final LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
    LocalDate endDate = now.plusDays(StockAppConstants.DAYS_TO_PREDICT_AFTER);
    List<PredictedTicker> queryList = new ArrayList<>();
    startDate.datesUntil(endDate)
             .forEach(localDate -> {
               Instant instantAtTime = Utils.getInstantAtTime(localDate, Utils.MIDNIGHT);
               queryList.add(new PredictedTicker(ticker, Method.PREVIOUS_DAY, instantAtTime));
               queryList.add(new PredictedTicker(ticker, Method.CORRELATION, instantAtTime));
               queryList.add(new PredictedTicker(ticker, Method.CORRELATION2, instantAtTime));
               queryList.add(new PredictedTicker(ticker, Method.CORRELATION3, instantAtTime));
             });
    final List<PredictedTicker> predictions = fetchPredictedTicker(queryList).stream()
                                                                             .filter(p -> p.getPredictedDate()
                                                                                           .isAfter(daysAgo))
                                                                             .sorted(Comparator.comparing(
                                                                                 PredictedTicker::getPredictedDate))
                                                                             .collect(Collectors.toList());
    List<AccuracyData> accuracyQueryList = new ArrayList<>();
    List<AnalyzedData> analyzedQueryList = new ArrayList<>();
    Arrays.stream(Method.values())
          .forEach(method -> {
            accuracyQueryList.add(new AccuracyData(ticker, method));
            analyzedQueryList.add(new AnalyzedData(ticker, method));
          });

    List<AccuracyData> accuracyData = fetchAccuracyData(accuracyQueryList);
    List<AnalyzedData> analyzedData = fetchAnalyzedData(analyzedQueryList);

    PredictionChart predictionChart = new PredictionChart(ticker);
    predictionChart.setLabels(predictions.stream()
                                         .filter(pt -> pt.getMethod()
                                                         .equals(Method.PREVIOUS_DAY))
                                         .map(pt -> {
                                           final SimpleDateFormat formatter = new SimpleDateFormat("MM/dd");
                                           return formatter.format(Date.from(pt.getPredictedDate()));
                                         })
                                         .collect(Collectors.toList()));

    final List<List<Double>> dataArrayList = new ArrayList<>();
    // this needs to be in this order for the charts
    dataArrayList.add(predictions.stream()
                                 .filter(pt -> pt.getMethod()
                                                 .equals(Method.PREVIOUS_DAY))
                                 .map(PredictedTicker::getActualClosePrice)
                                 .collect(Collectors.toList()));
    dataArrayList.add(predictions.stream()
                                 .filter(pt -> pt.getMethod()
                                                 .equals(Method.PREVIOUS_DAY))
                                 .map(PredictedTicker::getPredictedClosePrice)
                                 .collect(Collectors.toList()));

    dataArrayList.add(predictions.stream()
                                 .filter(pt -> pt.getMethod()
                                                 .equals(Method.CORRELATION))
                                 .map(PredictedTicker::getPredictedClosePrice)
                                 .collect(Collectors.toList()));

    dataArrayList.add(predictions.stream()
                                 .filter(pt -> pt.getMethod()
                                                 .equals(Method.CORRELATION2))
                                 .map(PredictedTicker::getPredictedClosePrice)
                                 .collect(Collectors.toList()));
    dataArrayList.add(predictions.stream()
                                 .filter(pt -> pt.getMethod()
                                                 .equals(Method.CORRELATION3))
                                 .map(PredictedTicker::getPredictedClosePrice)
                                 .collect(Collectors.toList()));

    predictionChart.setData(dataArrayList);
    predictionChart.setGeneratedTime(Instant.now());

    accuracyData.forEach(acc -> {
      predictionChart.getMae()
                     .put(acc.getMethod(), Optional.ofNullable(acc.getMeanAbsoluteError())
                                                   .orElse(0.0) * 100);
      predictionChart.getMse()
                     .put(acc.getMethod(), Optional.ofNullable(acc.getMeanSquaredError())
                                                   .orElse(0.0) * 100);
      predictionChart.getCue()
                     .put(acc.getMethod(), Optional.ofNullable(acc.getCustomError())
                                                   .orElse(0.0) * 100);
      predictionChart.getDaysAbove()
                     .put(acc.getMethod(), Optional.ofNullable(acc.getDaysHigher())
                                                   .orElse(0.0) * 100);
    });

    analyzedData.forEach(ad -> {
      predictionChart.getDollarReturn()
                     .put(ad.getMethod(), ad.getDollarReturn());
      predictionChart.getPercentReturn()
                     .put(ad.getMethod(), ad.getPercentReturn());
      predictionChart.getAmountToInvest()
                     .put(ad.getMethod(), ad.getAmountToInvest());
    });

    return predictionChart;
  }

  @Override
  public Action getAction() {
    return Action.UI;
  }

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_CHART;
  }

  @Override
  public Method getMethod() {
    return Method.ALL;
  }
}
