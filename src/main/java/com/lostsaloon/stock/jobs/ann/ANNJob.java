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

package com.lostsaloon.stock.jobs.ann;

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.ann.ANNEngine;
import com.lostsaloon.ann.DataSet;
import com.lostsaloon.ann.impl.NeuralNetwork;
import com.lostsaloon.stock.data.ANNResult;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.jobs.Job;
import com.lostsaloon.stock.jobs.prediction.closeprice.TickerMetrics;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.math3.stat.correlation.PearsonsCorrelation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ANNJob extends AbstractJob implements Job {
  private final Logger logger = LogManager.getLogger();

  @Override
  public String call() throws Exception {
    logger.traceEntry("Entering ANN Calculation");

    final LocalDate now = LocalDate.now();
    final LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
    final LocalDate endDate = now.plusDays(StockAppConstants.DAYS_TO_PREDICT_AFTER);

    final BlackBox<ANNResult> blackBox = DatabaseUtils.getDatabaseBlackBox();

    startDate.datesUntil(endDate)
             .parallel()
             .forEach(predictionDate -> {
               if (predictionDate.getDayOfWeek()
                                 .equals(DayOfWeek.SUNDAY) || predictionDate.getDayOfWeek()
                                                                            .equals(DayOfWeek.SATURDAY)) {
                 return;
               }

               logger.info("ANN Calculation running for {}", predictionDate);
               // create data set ....
               List<DataSet> sortedDataset = createDatasetForTraining(predictionDate);
               if (sortedDataset.size() <= 0) {
                 logger.info("No data sets for training on {}", predictionDate);
                 return;
               }
               logger.debug("{}: Training network with : {}", predictionDate, sortedDataset.stream()
                                                                                           .map(DataSet::getId)
                                                                                           .collect(Collectors.toList()));
               // train network for the day ...
               final ANNEngine engine = new ANNEngine();
               final NeuralNetwork neuralNetwork = engine.trainNetwork(sortedDataset, 0.001);
               logger.info("{}: Network trained : {}", predictionDate, neuralNetwork.getConfiguration()
                                                                                    .getNodeConfig());
               // for each ticker .... test network
               List<ANNResult> allResults = runNetwork(engine, now, predictionDate, neuralNetwork);
               try {
                 synchronized (blackBox) {
                   logger.info("Updating {} rows for prediction date {}", allResults.size(), predictionDate);
                   allResults.forEach(annResult -> {
                     try {
                       blackBox.update(annResult);
                     } catch (BlackBoxException e) {
                       logger.catching(e);
                     }
                   });
                   //                   blackBox.update(allResults);
                 }
               } catch (Exception e) {
                 logger.catching(e);
               }
               logger.info("Updated {} rows for prediction date {}", allResults.size(), predictionDate);
             });
    logger.info("Finished ANN Calculation");
    getCompletableFuture().complete(getName());
    return getName();
  }

  private double correlation(List<DailyTicker> leftTickerList, List<DailyTicker> rightTickerList) {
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
    return correlation;
  }

  private List<DataSet> createDatasetForTraining(LocalDate predictionDate) {
    List<DataSet> dataSets = new ArrayList<>();
    final List<String> bestTicker = getBestTickersOn(predictionDate.minusDays(1));

    // for each ticker ... create dataset ...
    DatabaseUtils.getTickerList()
                 .forEach(ticker -> {
                   List<DailyTicker> dt2 = getDailyTickers(ticker, predictionDate.minusDays(1), 3);
                   if (dt2.size() < 3) {
                     return;
                   }
                   final Double endPrice = dt2.get(2)
                                              .getEndPrice();
                   if (endPrice == null || dt2.get(1)
                                              .getEndPrice() == null || endPrice <= 0.0 /*END_PRICE_THRESHOLD*/) {
                     return;
                   }
                   double expectedValue = endPrice / dt2.get(1)
                                                        .getEndPrice();
                   //                   expectedValue = expectedValue * 1000;
                   //                   if (expectedValue > 1.200) {
                   //                     expectedValue = 100.0;
                   //                   } else {
                   //                     expectedValue = 1.0;
                   //                   }

                   List<Double> inputData = getInputData(predictionDate.minusDays(1), ticker, bestTicker);

                   DataSet ds = DataSet.builder()
                                       .setId(ticker)
                                       .setPriority(endPrice * expectedValue)
                                       .setInputData(inputData)
                                       .setOutputData(Arrays.asList(expectedValue));
                   logger.debug("Dataset for {} on prediction date:{} : endPrice: {} Expected: {} :: {}", ticker, predictionDate,
                                endPrice, expectedValue, dt2);
                   dataSets.add(ds);
                 });

    // sort and pick data set
    return dataSets.stream()
                   .sorted(Comparator.comparing(DataSet::getPriority)
                                     .reversed())
                   .limit(StockAppConstants.NO_OF_TICKER_TO_TRAIN)
                   .collect(Collectors.toList());
    //    return dataSets;
  }

  @Override
  public Action getAction() {
    return Action.ANN;
  }

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_ANN;
  }

  @Override
  public Method getMethod() {
    return Method.ALL;
  }

  private List<String> getBestTickersOn(LocalDate localDate) {
    final List<String> bestTickers = new ArrayList<>();
    if (StockAppConstants.NO_TICKER_FOR_CORR < 1) {
      return bestTickers;
    }

    final ANNResult row = new ANNResult("*", localDate);
    List<ANNResult> annResults = new ArrayList<>();
    try {
      annResults = DatabaseUtils.<ANNResult>getDatabaseBlackBox()
                                .fetch(row);
      logger.info("Fetched {} ANN Results for date: {}", annResults.size(), localDate);
      if (annResults.size() > StockAppConstants.NO_TICKER_FOR_CORR) {
        annResults.sort(Comparator.comparing(ANNResult::getActual));
        for (int i = annResults.size() - StockAppConstants.NO_TICKER_FOR_CORR; i < annResults.size(); i++) {
          bestTickers.add(annResults.get(i)
                                    .getTicker());
        }
      }
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    if (bestTickers.size() > 0 || localDate.isBefore(LocalDate.parse("2021-01-01"))) {
      return bestTickers;
    } else {
      return getBestTickersOn(localDate.minusDays(1));
    }
  }

  private List<Double> getInputData(LocalDate localDate, String ticker, List<String> bestTicker) {
    int startIndex = 2;
    int lastIndex = startIndex + StockAppConstants.NO_OF_DAYS_AS_INPUTS;
    Random random = new Random();

    List<Double> inputList = new ArrayList<>();
    for (int i = startIndex; i < lastIndex; i++) {
      List<DailyTicker> dt = getDailyTickers(ticker, localDate, i);

      for (int j = 0; j < bestTicker.size(); j++) {
        List<DailyTicker> bDt = getDailyTickers(bestTicker.get(j), localDate, i);
        inputList.add(correlation(bDt, dt));
      }

      TickerMetrics tm = new TickerMetrics(ticker, dt);
      //      inputList.add(tm.getBandWidth());
      //      inputList.add(tm.getRateOfChange());
      //      inputList.add(tm.getEndPriceMomentum() * tm.getUpperBand() / tm.getEndPrice());
      //      inputList.add(tm.getHighPriceMomentum() * tm.getUpperBand() / tm.getEndPrice());
      //      inputList.add(tm.getEndPriceMomentum());
      inputList.add(tm.getUpperBand() / tm.getEndPrice());
      //      inputList.add(tm.getLowerBand() / tm.getEndPrice());
      inputList.add(tm.getWeightedMovingAverage() / tm.getEndPrice());
      //      inputList.add(tm.getHighPriceMomentum());
      //      inputList.add(tm.getLowPriceMomentum());
      inputList.add(tm.getAtr() / tm.getEndPrice());
      //      inputList.add(tm.getOpenPriceMomentum());
      inputList.add(tm.getBandWidth() / tm.getEndPrice());
      //      inputList.add(new Sigmoid().value(tm.getVolumeMomentum())); // NO
      //      inputList.add(tm.getEndPriceMomentum() * tm.getHighPriceMomentum() * tm.getOpenPriceMomentum() * tm
      //     .getLowPriceMomentum());
      //      inputList.add(tm.getEndPriceMomentum() + (tm.getAtr() / tm.getEndPrice()));
      //      inputList.add(tm.getHighPriceMomentum() / tm.getEndPriceMomentum());
      //      inputList.add(tm.getFirstHighPrice() - tm.getFirstLowPrice());
      //      inputList.add(tm.getSimpleMovingAverage() / tm.getEndPrice());
      //      inputList.add(tm.getEndPrice());
      //      inputList.add(tm.getHighPrice());
      //      inputList.add(tm.getLowPrice());
      //      inputList.add(random.nextDouble());
    }
    return inputList;
  }

  private List<ANNResult> runNetwork(ANNEngine engine, LocalDate now, LocalDate predictionDate, NeuralNetwork neuralNetwork) {
    List<ANNResult> allResults = new ArrayList<>();
    List<String> bestTicker = getBestTickersOn(predictionDate.minusDays(1));
    DatabaseUtils.getTickerList()
                 .forEach(ticker -> {
                   logger.debug("Running network for {} on {}", ticker, predictionDate);
                   final List<DailyTicker> dt2 = getDailyTickers(ticker, predictionDate, 2);
                   Instant lastUpdated = Instant.EPOCH;
                   try {
                     List<JobUpdateStatus> lastUpdate = DatabaseUtils.<JobUpdateStatus>getDatabaseBlackBox()
                                                                     .fetch(new JobUpdateStatus(ticker, Action.FETCH, Method.ALL));
                     if (!lastUpdate.isEmpty()) {
                       lastUpdated = lastUpdate.get(0)
                                               .getLastUpdate();
                     }
                   } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
                     logger.catching(e);
                   }
                   if (dt2.size() < 2) {
                     logger.debug("{} ticker has less than 2 data points on {}", ticker, predictionDate);
                     final ANNResult annResult = new ANNResult(ticker, predictionDate, 0.0, 0.0);
                     annResult.setTickerLastUpdated(lastUpdated);
                     allResults.add(annResult);
                     return;
                   }

                   double change = 0.0;
                   DailyTicker lastDt = dt2.get(1);
                   DailyTicker firstDt = dt2.get(0);
                   if (lastDt.getEndPrice() == null || firstDt.getEndPrice() == null
                       || lastDt.getEndPrice() < StockAppConstants.END_PRICE_THRESHOLD
                       || firstDt.getEndPrice() < StockAppConstants.END_PRICE_THRESHOLD) {
                     logger.debug("{} ticker has no valid end price on {}", ticker, predictionDate);
                     final ANNResult annResult = new ANNResult(ticker, predictionDate, 0.0, 0.0);
                     annResult.setTickerLastUpdated(lastUpdated);
                     allResults.add(annResult);
                     return;
                   }
                   if (predictionDate.isBefore(now.plusDays(1))) {
                     change = lastDt.getEndPrice() / firstDt.getEndPrice();
                   }

                   List<Double> inputData = getInputData(predictionDate.minusDays(1), ticker, bestTicker);
                   final DataSet dataSet = DataSet.builder()
                                                  .setId(ticker)
                                                  .setInputData(inputData)
                                                  .setOutputData(Arrays.asList(0.0));
                   Double result = engine.testNetwork(neuralNetwork, dataSet);
                   if (lastDt.getEndPrice() < StockAppConstants.END_PRICE_THRESHOLD) {
                     result = 0.0;
                   }

                   final ANNResult annResult = new ANNResult(ticker, predictionDate, result, change);
                   annResult.setTickerLastUpdated(lastUpdated);
                   annResult.setEndPriceOne(lastDt.getEndPrice());
                   annResult.setEndPriceTwo(firstDt.getEndPrice());
                   logger.debug("Running ANN Network {} on {} => {} : {}", ticker, predictionDate, annResult, dt2);
                   allResults.add(annResult);
                 });
    return allResults;
  }
}
