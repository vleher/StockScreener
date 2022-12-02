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

import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.TickerAnalysis;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.jobs.prediction.closeprice.TickerMetrics;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CalculateAnalysisMetricsJob extends AbstractJob {
  private final Logger logger = LogManager.getLogger();

  public CalculateAnalysisMetricsJob() {
    setTicker("***");
  }

  @Override
  public String call() throws Exception {
    logger.traceEntry("Starting metrics calculation job");
    try {
      final long startTime = System.nanoTime();
      List<TickerAnalysis> metrics = calculateMetrics();
      DatabaseUtils.<TickerAnalysis>getDatabaseBlackBox().update(metrics);
      DatabaseUtils.getDatabaseBlackBox()
                   .update(new JobUpdateStatus(getTicker(), getAction(), getMethod(), Instant.now()));

      final long endTime = System.nanoTime();
      logger.info("Generated metrics data in {} secs", (endTime - startTime) / 1e9);
    } catch (Exception e) {
      logger.catching(e);
    }
    logger.traceExit("Finished metrics calculation job");
    getCompletableFuture().complete(getName());
    return getName();
  }

  private List<TickerAnalysis> calculateMetrics() {
    final LocalDate now = LocalDate.now();
    final LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
    List<TickerAnalysis> tickerAnalysisList = new ArrayList<>();
    DatabaseUtils.getTickerList()
                 .forEach(ticker -> {
                   startDate.datesUntil(now)
                            .forEach(localDate -> {
                              Instant instant = Utils.getInstantAtTime(localDate, Utils.MIDNIGHT);
                              List<DailyTicker> dailyTickers = getDailyTickers(ticker, localDate, 2);
                              if (dailyTickers.size() > 1) {
                                final Double y = dailyTickers.get(0)
                                                             .getEndPrice();
                                Double t = dailyTickers.get(1)
                                                       .getEndPrice();
                                logger.debug("{} ({}) : {} / {}", ticker, localDate, y, t);
                                if (t / y > 0.0) {
                                  final TickerAnalysis m = new TickerAnalysis(ticker, instant);
                                  m.setPercentChange(t / y);
                                  List<DailyTicker> dt = getDailyTickers(ticker, localDate.minusDays(1), 20);
                                  final TickerMetrics tm20 = new TickerMetrics(ticker, dt);
                                  m.getMetrics()
                                   .put("UB-20", tm20.getUpperBand());
                                  m.getMetrics()
                                   .put("BW-20", tm20.getBandWidth());
                                  m.getMetrics()
                                   .put("WMA-20", tm20.getWeightedMovingAverage());
                                  m.getMetrics()
                                   .put("SMA-20", tm20.getSimpleMovingAverage());
                                  m.getMetrics()
                                   .put("MOM-20", tm20.getEndPriceMomentum());

                                  dt = getDailyTickers(ticker, localDate.minusDays(1), 10);
                                  final TickerMetrics tm10 = new TickerMetrics(ticker, dt);
                                  m.getMetrics()
                                   .put("UB-10", tm10.getUpperBand());
                                  m.getMetrics()
                                   .put("BW-10", tm10.getBandWidth());
                                  m.getMetrics()
                                   .put("WMA-10", tm10.getWeightedMovingAverage());
                                  m.getMetrics()
                                   .put("SMA-10", tm10.getSimpleMovingAverage());
                                  m.getMetrics()
                                   .put("MOM-10", tm10.getEndPriceMomentum());

                                  dt = getDailyTickers(ticker, localDate.minusDays(1), 5);
                                  final TickerMetrics tm5 = new TickerMetrics(ticker, dt);
                                  m.getMetrics()
                                   .put("UB-05", tm5.getUpperBand());
                                  m.getMetrics()
                                   .put("BW-05", tm5.getBandWidth());
                                  m.getMetrics()
                                   .put("WMA-05", tm5.getWeightedMovingAverage());
                                  m.getMetrics()
                                   .put("SMA-05", tm5.getSimpleMovingAverage());
                                  m.getMetrics()
                                   .put("MOM-05", tm5.getEndPriceMomentum());
                                  AtomicBoolean flag = new AtomicBoolean();

                                  // computed values
                                  double computedValue = 0.0;

                                  /*if (tm5.getUpperBand() > tm10.getUpperBand()) {
                                    computedValue += 100.0; // +30.75 (.5276/.3387)
                                  }*/
                                 /* if (tm5.getUpperBand() > tm20.getUpperBand()) {
                                    computedValue += 100.0; // +32.56 (.5244/.2929)
                                  }*/
                                  /*if (tm10.getUpperBand() > tm20.getUpperBand()) {
                                    computedValue += 100.0; // +23.98 (.5986/.4268)
                                  }*/
                                  /*final double upperBandAvg =
                                      (tm5.getUpperBand() + tm10.getUpperBand() + tm20.getUpperBand()) / (3 * tm5.getUpperBand());
                                  if (upperBandAvg > 0.90 && upperBandAvg < 1.1) {
                                    computedValue += 100; //-5.91 (.8831/.9643)
                                  }*/

                                  /*if (tm5.getUpperBand() > tm10.getUpperBand() && tm5.getUpperBand() > tm20.getUpperBand()) {
                                    computedValue += 100.0; //33.9 (.4330/.2094)
                                  }*/
                                  /*if (tm5.getUpperBand() > tm10.getUpperBand() && tm5.getUpperBand() > tm20.getUpperBand()
                                      && tm10.getUpperBand() > tm20.getUpperBand()) {
                                    computedValue += 100.0; //32.49 (.3738/.1627)
                                  }*/

                                  /*if (tm5.getBandWidth() > tm20.getBandWidth()) {
                                    computedValue += 29.6; // +29.6 (.2098/.0934)
                                  }*/
                                  /*if (tm5.getBandWidth() > tm10.getBandWidth()) {
                                    computedValue += 26.40; //+26.4 (.3028/.2017)
                                  }*/
                                  /*if (tm10.getBandWidth() > tm20.getBandWidth()) {
                                    computedValue += 25.78; //+25.78 (.3199/.2288)
                                  }*/
                                  /*double bwAvg =
                                      (tm5.getBandWidth() + tm10.getBandWidth() + tm20.getBandWidth()) / (3 * tm5.getBandWidth());
                                  if (bwAvg > 0.5 && bwAvg < 2.5) {
                                    computedValue += 100; (.8882/.84165)
                                  }*/

                                  /*if (tm5.getBandWidth() > tm20.getBandWidth() && tm5.getBandWidth() > tm10.getBandWidth()) {
                                    computedValue += 29.17; // 29.17 (.1659/.0675)
                                  }*/
                                  /*if (tm5.getBandWidth() > tm20.getBandWidth() && tm5.getBandWidth() > tm10.getBandWidth()
                                      && tm10.getBandWidth() > tm20.getBandWidth()) {
                                    computedValue += 29.58; //29.58 (.1235/.0426)
                                  }*/

                                  if (tm5.getUpperBand() > tm10.getUpperBand() && tm5.getUpperBand() > tm20.getUpperBand()
                                      && tm5.getBandWidth() > tm20.getBandWidth() && tm5.getBandWidth() > tm10.getBandWidth()
                                      && tm10.getBandWidth() > tm20.getBandWidth()) {
                                    computedValue += 100; // 30.62 (.1170/.0320)
                                  }
/*
                                  if (tm5.getSimpleMovingAverage() > tm10.getSimpleMovingAverage()) {
                                    computedValue += 16.05; //+16.05
                                  }
                                  if (tm5.getSimpleMovingAverage() > tm20.getSimpleMovingAverage()) {
                                    computedValue += 15.96; //+15.96
                                  }
                                  if (tm10.getSimpleMovingAverage() > tm20.getSimpleMovingAverage()) {
                                    computedValue += 15.48; //+15.48
                                  }
                                  */
                                  /*final double smaAvg =
                                      (tm5.getSimpleMovingAverage() + tm10.getSimpleMovingAverage() + tm20.getSimpleMovingAverage())
                                          / (3 * tm5.getSimpleMovingAverage());
                                  if (smaAvg > 0.8 && smaAvg < 1.1) {
                                    computedValue += 100; //-7.29
                                  }
                                  final double wmaAvg = (tm5.getWeightedMovingAverage() + tm10.getWeightedMovingAverage()
                                      + tm20.getWeightedMovingAverage()) / (3 * tm5.getWeightedMovingAverage());
                                  if (wmaAvg > 0.8 && wmaAvg < 1.2) {
                                    computedValue += 100;
                                  }*/

/*
                                  if (tm5.getWeightedMovingAverage() > tm10.getWeightedMovingAverage()) {
                                    computedValue += 12.21; //+12.21
                                  }
                                  if (tm5.getWeightedMovingAverage() > tm10.getWeightedMovingAverage()) {
                                    computedValue += 12.21; //+12.21
                                  }
                                  if (tm10.getWeightedMovingAverage() > tm20.getWeightedMovingAverage()) {
                                    computedValue += 9.19; //+9.19
                                  }

                                  if (tm5.getMomentum() > tm10.getMomentum()) {
                                    computedValue += 0.88; //+0.88
                                  }
                                  if (tm5.getMomentum() < tm20.getMomentum()) {
                                    computedValue += 5.67; //+5.67
                                  }
                                  if (tm10.getMomentum() < tm20.getMomentum()) {
                                    computedValue += 8.07; //8.07
                                  }

                                  if (tm5.getSimpleMovingAverage() > tm5.getWeightedMovingAverage()) {
                                    computedValue += 23.09; //+23.09
                                  }
                                  if (tm10.getSimpleMovingAverage() > tm10.getWeightedMovingAverage()) {
                                    computedValue += 18.71; //+18.71
                                  }
                                  if (tm20.getSimpleMovingAverage() > tm20.getWeightedMovingAverage()) {
                                    computedValue += 14.42; //+14.42
                                  }

                                  if (tm5.getSimpleMovingAverage() > tm10.getWeightedMovingAverage()) {
                                    computedValue += 17.02; //+17.02
                                  }

                                  if (tm5.getAtr() > tm10.getAtr()) {
                                    computedValue += 24.53; // +24.53
                                  }
                                  if (tm5.getAtr() > tm20.getAtr()) {
                                    computedValue += 25.43; // +25.43
                                  }
                                  if (tm10.getAtr() > tm20.getAtr()) {
                                    computedValue += 20.76; // +20.76
                                  }*/

                                  /*final double atrAvg = (tm5.getAtr() + tm10.getAtr() + tm20.getAtr()) / (3 * tm5.getAtr());
                                  if (atrAvg > 0.5 && atrAvg < 1.35) {
                                    computedValue += 100.0; //-1.4
                                  }

                                  double momAvg =
                                      (tm5.getMomentum() + tm10.getMomentum() + tm20.getMomentum()) / (3 * tm5.getMomentum());
                                  if (momAvg > 0.8 && momAvg < 1.5) {
                                    computedValue += 100;
                                  }*/

                                  m.getMetrics()
                                   .put("CV", computedValue);

                                  tickerAnalysisList.add(m);
                                }
                              }
                            });
                 });
    logger.info("found {} ticker metrics data by analysis", tickerAnalysisList.size());
    return tickerAnalysisList;
  }

  @Override
  public Action getAction() {
    return Action.METRICS;
  }

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_OVERALL;
  }

  @Override
  public Method getMethod() {
    return Method.ALL;
  }
}
