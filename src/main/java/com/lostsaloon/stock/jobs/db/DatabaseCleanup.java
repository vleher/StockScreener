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

package com.lostsaloon.stock.jobs.db;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.ANNResult;
import com.lostsaloon.stock.data.AccuracyData;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.data.TickerAnalysis;
import com.lostsaloon.stock.data.TickerData;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob.Action;
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DatabaseCleanup implements Runnable {

  private static final String ACTION = "databasecleanup";
  private final Logger logger = LogManager.getLogger();

  @Override
  public void run() {
    logger.traceEntry("Starting Database Cleanup Job");
    try {
      cleanTickerData();
      cleanDailyTickerData();
      cleanStatusUpdates();
      cleanPredictions();
      cleanAccuracyData();
      cleanTickerAnalysis();
      cleanANNResult();
    } catch (Exception e) {
      logger.catching(e);
    }
    logger.traceExit("Finished Database Cleanup Job");
  }

  private void cleanTickerData()
      throws StockApplicationException, ConfigurationException, BlackBoxException {
    BlackBox<TickerData> blackBox = DatabaseUtils.getDatabaseBlackBox();
    List<TickerData> listOfStocks = blackBox.search(new TickerData());
    List<JobUpdateStatus> queryList =
        listOfStocks.stream()
            .map(
                tickerData -> new JobUpdateStatus(tickerData.getSymbol(), Action.FETCH, Method.ALL))
            .collect(Collectors.toList());
    List<JobUpdateStatus> statuses =
        DatabaseUtils.<JobUpdateStatus>getDatabaseBlackBox().fetch(queryList);
    Instant deleteby =
        Instant.now().minus(StockAppConstants.DAYS_TO_PREDICT_BEFORE, ChronoUnit.DAYS);
    List<TickerData> deleteList =
        statuses.stream()
            .filter(jobUpdateStatus -> jobUpdateStatus.getLastUpdate().isBefore(deleteby))
            .map(jobUpdateStatus -> new TickerData(jobUpdateStatus.getSymbol()))
            .collect(Collectors.toList());
    logger.info(
        "Deleting {} tickers from list. Deleted tickers: {}", deleteList.size(), deleteList);
    blackBox.delete(deleteList);
  }

  private void cleanDailyTickerData()
      throws ConfigurationException, StockApplicationException, BlackBoxException {
    BlackBox<DailyTicker> tickerBlackBox = DatabaseUtils.getDatabaseBlackBox();
    DailyTicker dailyTicker = new DailyTicker();
    List<DailyTicker> dailyTickers = tickerBlackBox.search(dailyTicker);
    final Instant deleteByDate =
        Instant.now().minus(StockAppConstants.MAX_DAYS_DATA_TO_KEEP, ChronoUnit.DAYS);
    List<DailyTicker> deleteList =
        dailyTickers.stream()
            .filter(dt -> canBeDeleted(deleteByDate, dt))
            .collect(Collectors.toList());
    logger.info("Deleting {} rows of daily ticker data", deleteList.size());
    tickerBlackBox.delete(deleteList);
  }

  private void cleanStatusUpdates()
      throws BlackBoxException, ConfigurationException, StockApplicationException {
    BlackBox<JobUpdateStatus> statusBlackbox = DatabaseUtils.getDatabaseBlackBox();
    JobUpdateStatus updateStatus = new JobUpdateStatus();
    List<JobUpdateStatus> results = statusBlackbox.search(updateStatus);
    List<JobUpdateStatus> deleteList =
        results.stream().filter(this::canBeDeleted).collect(Collectors.toList());
    logger.info("Deleting {} rows of status updates", deleteList.size());
    statusBlackbox.delete(deleteList);
  }

  private void cleanPredictions()
      throws ConfigurationException, StockApplicationException, BlackBoxException {
    BlackBox<PredictedTicker> tickerBlackBox = DatabaseUtils.getDatabaseBlackBox();
    final Instant deleteByDate =
        Instant.now().minus(StockAppConstants.DAYS_TO_PREDICT_BEFORE, ChronoUnit.DAYS);
    AtomicInteger total = new AtomicInteger(0);
    DatabaseUtils.getTickerList()
        .forEach(
            ticker -> {
              PredictedTicker pt = new PredictedTicker();
              pt.setTicker(ticker);
              try {
                List<PredictedTicker> results = tickerBlackBox.fetch(pt);
                List<PredictedTicker> deleteList =
                    results.stream()
                        .filter(p -> canBeDeleted(deleteByDate, p))
                        .collect(Collectors.toList());
                logger.debug(
                    "Deleting {} rows of predicted ticker for {}", deleteList.size(), ticker);
                tickerBlackBox.delete(deleteList);
                total.addAndGet(deleteList.size());
              } catch (BlackBoxException e) {
                logger.catching(e);
              }
            });
    logger.info("Deleting {} rows of predicted tickers", total.get());
  }

  private void cleanAccuracyData()
      throws ConfigurationException, StockApplicationException, BlackBoxException {
    BlackBox<AccuracyData> blackBox = DatabaseUtils.getDatabaseBlackBox();
    List<AccuracyData> results = blackBox.search(new AccuracyData());
    final Instant deleteByDate =
        Instant.now().minus(StockAppConstants.DAYS_TO_PREDICT_BEFORE, ChronoUnit.DAYS);
    List<AccuracyData> deleteList =
        results.stream()
            .filter(accuracyData -> canBeDeleted(deleteByDate, accuracyData))
            .collect(Collectors.toList());
    logger.info("Deleting {} rows of accuracy data", deleteList.size());
    blackBox.delete(deleteList);
  }

  private void cleanTickerAnalysis()
      throws ConfigurationException, StockApplicationException, BlackBoxException {
    BlackBox<TickerAnalysis> blackBox = DatabaseUtils.getDatabaseBlackBox();
    List<TickerAnalysis> tickerAnalysisList = blackBox.search(new TickerAnalysis());
    final Instant deleteByDate =
        Instant.now().minus(StockAppConstants.MAX_DAYS_DATA_TO_KEEP, ChronoUnit.DAYS);
    List<TickerAnalysis> deleteList =
        tickerAnalysisList.stream()
            .filter(tickerAnalysis -> canBeDeleted(deleteByDate, tickerAnalysis))
            .collect(Collectors.toList());
    logger.info("Deleting {} rows of ticker analysis data", deleteList.size());
    blackBox.delete(deleteList);
  }

  private void cleanANNResult()
      throws ConfigurationException, StockApplicationException, BlackBoxException {
    BlackBox<ANNResult> blackBox = DatabaseUtils.getDatabaseBlackBox();
    List<ANNResult> annResults = blackBox.search(new ANNResult());
    final LocalDate deletionDate =
        LocalDate.now().minusDays(StockAppConstants.MAX_DAYS_DATA_TO_KEEP);
    List<ANNResult> deleteList =
        annResults.stream()
            .filter(annResult -> canBeDeleted(deletionDate, annResult))
            .collect(Collectors.toList());
    logger.info("Deleting {} rows of ANN result data", deleteList.size());
    blackBox.delete(deleteList);
  }

  private boolean canBeDeleted(Instant deleteByDate, DailyTicker dailyTicker) {
    return dailyTicker.getCurrentDateTime() == null
        || dailyTicker.getCurrentDateTime().isBefore(deleteByDate);
  }

  private boolean canBeDeleted(JobUpdateStatus status) {
    return status.getLastUpdate() == null;
  }

  private boolean canBeDeleted(Instant deleteByDate, PredictedTicker predictedTicker) {
    return predictedTicker.getPredictedDate() == null
        || predictedTicker.getPredictedDate().isBefore(deleteByDate);
  }

  private boolean canBeDeleted(Instant deleteByDate, AccuracyData accuracyData) {
    return false;
  }

  private boolean canBeDeleted(Instant deleteByDate, TickerAnalysis tickerAnalysis) {
    return tickerAnalysis.getPredictionDate() == null
        || tickerAnalysis.getPredictionDate().isBefore(deleteByDate);
  }

  private boolean canBeDeleted(LocalDate deletionDate, ANNResult annResult) {
    return annResult.getLocalDate() == null || annResult.getLocalDate().isBefore(deletionDate);
  }
}
