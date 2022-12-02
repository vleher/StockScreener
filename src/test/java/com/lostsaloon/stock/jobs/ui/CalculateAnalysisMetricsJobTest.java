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

import com.lostsaloon.stock.data.TickerAnalysis;
import com.lostsaloon.stock.jobs.load.ReloadDailyTickerData;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CalculateAnalysisMetricsJobTest {
  private final Logger logger = LogManager.getLogger();

  @BeforeAll
  static void beforeAll() {
    new ReloadDailyTickerData().call();
  }

  @Test
  void calculateMetrics() throws Exception {
    new CalculateAnalysisMetricsJob().call();

    List<TickerAnalysis> queryList = new ArrayList<>();
    LocalDate now = LocalDate.now();
    final LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
    DatabaseUtils.getTickerList()
                 .forEach(s -> {
                   startDate.datesUntil(now)
                            .forEach(localDate -> queryList.add(
                                new TickerAnalysis(s, Utils.getInstantAtTime(localDate, Utils.MIDNIGHT))));
                 });
    List<TickerAnalysis> tickerData = DatabaseUtils.<TickerAnalysis>getDatabaseBlackBox().fetch(queryList);
    logger.info("fetched {} rows from DB", tickerData.size());
    final OptionalDouble topAverage = tickerData.stream()
                                                .filter(tickerAnalysis -> tickerAnalysis.getPercentChange() > 1.10)
                                                .mapToDouble(t -> Double.valueOf((String) t.getMetrics()
                                                                                           .get("CV")))
                                                .average();
    final OptionalDouble lowAverage = tickerData.stream()
                                                .filter(tickerAnalysis -> tickerAnalysis.getPercentChange() <= 1.10)
                                                .mapToDouble(tickerAnalysis -> Double.valueOf((String) tickerAnalysis.getMetrics()
                                                                                                                     .get("CV")))
                                                .average();
    logger.info("The CV top average: {} and lower average: {} : Diff : {}", topAverage.orElse(0.0), lowAverage.orElse(0.0),
                topAverage.orElse(0.0) - lowAverage.orElse(0.0));
    long highCount = tickerData.stream()
                               .filter(tickerAnalysis -> tickerAnalysis.getPercentChange() > 1.10)
                               .count();

    List<TickerAnalysis> positiveCV = tickerData.stream()
                                                .filter(tickerAnalysis -> {
                                                  double cv = Double.parseDouble((String) tickerAnalysis.getMetrics()
                                                                                                        .get("CV"));
                                                  return tickerAnalysis.getPercentChange() > 1.10 && cv > 0.0;
                                                })
                                                .collect(Collectors.toList());
    List<TickerAnalysis> negativeCV = tickerData.stream()
                                                .filter(tickerAnalysis -> {
                                                  double cv = Double.parseDouble((String) tickerAnalysis.getMetrics()
                                                                                                        .get("CV"));
                                                  return tickerAnalysis.getPercentChange() < 1.10 && cv > 0.0;
                                                })
                                                .collect(Collectors.toList());
    logger.info("{} of {} is positive. {}", positiveCV.size(), highCount, ((double) positiveCV.size() / highCount));
    logger.info("{} of {} is negative. {}", negativeCV.size(), tickerData.size() - highCount,
                ((double) negativeCV.size() / (tickerData.size() - highCount)));
    startDate.datesUntil(now)
             .forEach(localDate -> {
               List<TickerAnalysis> todayList = tickerData.stream()
                                                          .filter(tickerAnalysis -> tickerAnalysis.getPredictionDate()
                                                                                                  .equals(Utils.getInstantAtTime(
                                                                                                      localDate, Utils.MIDNIGHT)))
                                                          .sorted(Comparator.comparing(tickerAnalysis -> Double.valueOf(
                                                              (String) tickerAnalysis.getMetrics()
                                                                                     .get("CV")), Comparator.reverseOrder()))
                                                          .limit(5)
                                                          .collect(Collectors.toList());
               List<TickerAnalysis> highList = tickerData.stream()
                                                         .filter(tickerAnalysis -> tickerAnalysis.getPredictionDate()
                                                                                                 .equals(Utils.getInstantAtTime(
                                                                                                     localDate, Utils.MIDNIGHT)))
                                                         .sorted(Comparator.comparing(TickerAnalysis::getPercentChange)
                                                                           .reversed())
                                                         .limit(5)
                                                         .collect(Collectors.toList());
               highList.forEach(tickerAnalysis -> {
                 logger.info("HIGH: {} : {} : {} : {}", localDate, tickerAnalysis.getTicker(), tickerAnalysis.getMetrics()
                                                                                                             .get("CV"),
                             tickerAnalysis.getPercentChange());
               });
               todayList.forEach(tickerAnalysis -> {
                 logger.info("PRED: {} : {} : {} : {}", localDate, tickerAnalysis.getTicker(), tickerAnalysis.getMetrics()
                                                                                                             .get("CV"),
                             tickerAnalysis.getPercentChange());
               });
             });
  }
}
