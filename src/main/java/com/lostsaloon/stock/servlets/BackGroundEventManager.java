/*
 *  Copyright 2020 viswadas leher <vleher@gmail.com>.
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

package com.lostsaloon.stock.servlets;

import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob.Action;
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import com.lostsaloon.stock.jobs.Job;
import com.lostsaloon.stock.jobs.analysis.AccuracyCalculator;
import com.lostsaloon.stock.jobs.ann.ANNJob;
import com.lostsaloon.stock.jobs.fetch.FetchListOfStocks;
import com.lostsaloon.stock.jobs.fetch.YahooFinance;
import com.lostsaloon.stock.jobs.load.ReloadDailyTickerData;
import com.lostsaloon.stock.jobs.portfolio.PortfolioAnalyzer;
import com.lostsaloon.stock.jobs.prediction.closeprice.ClosePricePredictor;
import com.lostsaloon.stock.jobs.ui.OverallDataPredictionJob;
import com.lostsaloon.stock.jobs.ui.PredictionChartGenerator;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class BackGroundEventManager implements ServletContextListener {

  private static final AtomicInteger fetchCount = new AtomicInteger(0);
  private final Logger logger = LogManager.getLogger();
  private JobScheduler jobScheduler;
  private DatabaseUtils databaseUtils;

  private void accuracyJobComplete(String jobName) {
    logger.traceEntry("accuracy job complete : {}", jobName);
    if (StringUtils.isBlank(jobName)) {
      return;
    }
    schedulePortfolioJob(getTickerFromJob(jobName), Method.valueOf(getMethodFromJob(jobName)));
  }

  private void annJobCompleted() {
    logger.info("ANN Prediction Job Complete");
    // 60 mins
    //    scheduleANNJob(StockAppConstants.ANN_COMPUTATION_MIN * 60 * 1000);
  }

  @Override
  public void contextInitialized(ServletContextEvent sce) {
    databaseUtils = new DatabaseUtils();
    jobScheduler = new JobScheduler();
    jobScheduler.scheduleJob(this::scheduleInitialTasks, 5, TimeUnit.SECONDS);
  }

  @Override
  public void contextDestroyed(ServletContextEvent sce) {
    logger.info("Shutting down scheduler");
    jobScheduler.shutdownNow();
  }

  private void dataReloadCompleted(String jobName) {
    logger.traceEntry("completed data reload : {}", jobName);
    if (StringUtils.isBlank(jobName)) {
      return;
    }
    final String ticker = getTickerFromJob(jobName);

    //    scheduleClosePricePredictorJobs(ticker, Method.PREVIOUS_DAY);
    //    scheduleClosePricePredictorJobs(ticker, Method.CORRELATION);
    //    scheduleClosePricePredictorJobs(ticker, Method.CORRELATION2);
    //    scheduleClosePricePredictorJobs(ticker, Method.CORRELATION3);
    //    scheduleANNJob();

    scheduleFetchJob();
  }

  private void fetchCompleted(String jobName) {
    logger.traceEntry("completed fetch : {}", jobName);
    if (StringUtils.isBlank(jobName)) {
      return;
    }
    final String ticker = getTickerFromJob(jobName);
    ReloadDailyTickerData job = new ReloadDailyTickerData(ticker);
    jobScheduler.addJob(job)
                .orTimeout(StockAppConstants.JOB_TIMEOUT, TimeUnit.MINUTES)
                .whenCompleteAsync((s, throwable) -> {
                  if (throwable != null) {
                    jobFailed(job.getName(), throwable);
                  } else {
                    dataReloadCompleted(s);
                  }
                });
    //    scheduleFetchJob();
  }

  private Optional<JobUpdateStatus> getJobUpdateStatus(String ticker, Action action, Method method) {
    logger.traceEntry("getJobUpdateStatus {} : {} : {}", ticker, action, method);
    List<JobUpdateStatus> resultList = null;
    try {
      resultList = DatabaseUtils.<JobUpdateStatus>getDatabaseBlackBox()
                                .fetch(new JobUpdateStatus(ticker, action, method));
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    if (resultList == null || resultList.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(resultList.get(0));
  }

  private String getMethodFromJob(String jobName) {
    String[] jn = jobName.split(":");
    return jn[1];
  }

  private String getTickerFromJob(String jobName) {
    String[] jn = jobName.split(":");
    return jn[2];
  }

  private void jobFailed(String name, Throwable throwable) {
    logger.error("Job {} failed with exception: {}", name, throwable);
  }

  private void portfolioJobComplete(String jobName) {
    logger.traceEntry();
    if (StringUtils.isBlank(jobName)) {
      return;
    }
    PredictionChartGenerator job = new PredictionChartGenerator(getTickerFromJob(jobName));
    jobScheduler.addJob(job)
                .orTimeout(StockAppConstants.JOB_TIMEOUT, TimeUnit.MINUTES)
                .whenCompleteAsync((s, throwable) -> {
                  if (throwable != null) {
                    jobFailed(job.getName(), throwable);
                  } else {
                    predictionChartComplete(s);
                  }
                });
  }

  private void predictionChartComplete(String jobName) {
    logger.traceEntry();
    if (StringUtils.isBlank(jobName)) {
      return;
    }

    jobScheduler.addJob(new OverallDataPredictionJob())
                .orTimeout(StockAppConstants.JOB_TIMEOUT, TimeUnit.MINUTES)
                .whenCompleteAsync((s, throwable) -> {
                  if (throwable != null) {
                    logger.error("Failure in overall prediction job: {}", throwable);
                  } else if (StringUtils.isNotBlank(s)) {
                    logger.info("Completed overall prediction job: {}", s);
                    scheduleFetchJob();
                  }
                });
    //    scheduleFetchJob();
  }

  private void predictionComplete(String jobName) {
    logger.traceEntry("prediction job complete : {}", jobName);
    if (StringUtils.isBlank(jobName)) {
      return;
    }
    scheduleAccuracyJob(getTickerFromJob(jobName), Method.valueOf(getMethodFromJob(jobName)));
  }

  private void scheduleANNJob(int delay) {
    final Job annJob = new ANNJob();
    jobScheduler.scheduleJob(annJob, delay, TimeUnit.MILLISECONDS)
                .whenComplete((s, throwable) -> annJobCompleted());
  }

  private void scheduleAccuracyJob(String ticker, Method method) {
    logger.traceEntry();
    Optional<JobUpdateStatus> predictorStatus = getJobUpdateStatus(ticker, Action.CP_PREDICTION, method);
    Optional<JobUpdateStatus> accuracyStatus = getJobUpdateStatus(ticker, Action.ACCURACY, method);
    boolean shouldSchedule = true;
    if (accuracyStatus.isPresent() && predictorStatus.isPresent()) {
      shouldSchedule = accuracyStatus.get()
                                     .getLastUpdate()
                                     .isBefore(predictorStatus.get()
                                                              .getLastUpdate());
    }
    AccuracyCalculator job = AccuracyCalculator.getJob(ticker, method);
    if (shouldSchedule) {
      jobScheduler.addJob(job)
                  .orTimeout(StockAppConstants.JOB_TIMEOUT, TimeUnit.MINUTES)
                  .whenCompleteAsync((s, throwable) -> {
                    if (throwable != null) {
                      jobFailed(job.getName(), throwable);
                    } else {
                      accuracyJobComplete(s);
                    }
                  });
    } else {
      accuracyJobComplete(job.getName());
    }
  }

  private boolean scheduleClosePricePredictorJobs(String ticker, Method method) {
    logger.traceEntry("scheduling close prediction for {}", ticker);
    Job job = ClosePricePredictor.getJob(ticker, method);
    jobScheduler.addJob(job)
                .orTimeout(StockAppConstants.JOB_TIMEOUT, TimeUnit.MINUTES)
                .whenCompleteAsync((s, throwable) -> {
                  if (throwable != null) {
                    jobFailed(job.getName(), throwable);
                  } else {
                    predictionComplete(s);
                  }
                });
    return true;
  }

  private synchronized void scheduleFetchJob() {
    List<String> tickerList = DatabaseUtils.getTickerList();
    String nextTicker = null;
    try {
      nextTicker = tickerList.get(fetchCount.getAndIncrement());
    } catch (Exception e) {
      logger.debug("exception getting next ticker. ignoring and resetting counter");
    }
    if (StringUtils.isBlank(nextTicker)) {
      logger.info("next ticker is null: {}", fetchCount.get());
      fetchCount.set(0);
      tickerList = DatabaseUtils.getTickerList(true);
      nextTicker = tickerList.get(fetchCount.getAndIncrement());
      scheduleANNJob(1000);
    }
    logger.info("next ticker : {} [{}]", nextTicker, fetchCount.get());
    //    jobScheduler.addJob(new FinnHubTickerProvider(nextTicker))
    //                .whenCompleteAsync((s, throwable) -> fetchCompleted(s));
    jobScheduler.addJob(new YahooFinance(nextTicker))
                .whenCompleteAsync((s, throwable) -> fetchCompleted(s));
  }

  private void scheduleInitialTasks() {
    //    jobScheduler.addJob(new CalculateAnalysisMetricsJob());
    jobScheduler.addJob(new ReloadDailyTickerData())
                .whenComplete((s, throwable) -> {
                  //                  jobScheduler.addJob(new CalculateAnalysisMetricsJob());
                  jobScheduler.addJob(new FetchListOfStocks());
                  scheduleANNJob(500);
                  for (int i = 0; i < StockAppConstants.NO_OF_PARALLEL_FETCH; i++) {
                    scheduleFetchJob();
                  }

                  //                  scheduleANNJob(1000); // in 1 second
                });
    //        jobScheduler.addJob(new FetchListOfStocks());
    //        scheduleFetchJob();
  }

  private void schedulePortfolioJob(String ticker, Method method) {
    logger.traceEntry();
    Optional<JobUpdateStatus> accuracyStatus = getJobUpdateStatus(ticker, Action.ACCURACY, method);
    Optional<JobUpdateStatus> portfolioStatus = getJobUpdateStatus(ticker, Action.PORTFOLIO, method);
    boolean shouldSchedule = true;
    if (portfolioStatus.isPresent() && accuracyStatus.isPresent()) {
      shouldSchedule = portfolioStatus.get()
                                      .getLastUpdate()
                                      .isBefore(accuracyStatus.get()
                                                              .getLastUpdate());
    }
    PortfolioAnalyzer job = PortfolioAnalyzer.getJob(ticker, method);
    if (shouldSchedule) {
      jobScheduler.addJob(job)
                  .orTimeout(StockAppConstants.JOB_TIMEOUT, TimeUnit.MINUTES)
                  .whenCompleteAsync((s, throwable) -> {
                    if (throwable != null) {
                      jobFailed(job.getName(), throwable);
                    } else {
                      portfolioJobComplete(s);
                    }
                  });
    } else {
      portfolioJobComplete(job.getName());
    }
  }
}
