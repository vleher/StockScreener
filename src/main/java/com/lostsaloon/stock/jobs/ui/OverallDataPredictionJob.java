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

import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.PredictionChart;
import com.lostsaloon.stock.data.Predictions;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class OverallDataPredictionJob extends AbstractJob {
  private final Logger logger = LogManager.getLogger();

  public OverallDataPredictionJob() {
    setTicker("***");
  }

  @Override
  public String call() {
    logger.traceEntry("Starting Overall prediction job");
    try {
      final long startTime = System.nanoTime();
      logger.debug("Generating overall prediction chart data");
      Predictions predictions = generateChartData();
      DatabaseUtils.getDatabaseBlackBox()
                   .update(predictions);
      DatabaseUtils.getDatabaseBlackBox()
                   .update(new JobUpdateStatus(getTicker(), getAction(), getMethod(), Instant.now()));
      final long endTime = System.nanoTime();
      logger.info("Generated overall prediction chart data in {} secs", (endTime - startTime) / 1e9);
    } catch (Exception e) {
      logger.catching(e);
    }
    logger.traceExit("Finished Prediction Chart Generator");
    getCompletableFuture().complete(getName());
    return getName();
  }

  private Predictions generateChartData() throws ConfigurationException, StockApplicationException, BlackBoxException {

    List<PredictionChart> queryList = DatabaseUtils.getTickerList()
                                                   .stream()
                                                   .map(PredictionChart::new)
                                                   .collect(Collectors.toList());
    Predictions predictions = new Predictions();
    List<PredictionChart> predictionCharts = DatabaseUtils.<PredictionChart>getDatabaseBlackBox().fetch(queryList);
    List<PredictionChart> filteredList = predictionCharts.stream()
                                                         /*.filter(pc -> {
                                                           Map<Method, Double> aReturn = pc.getDollarReturn();
                                                           Double aValue =
                                                               aReturn.getOrDefault(Method.CORRELATION, 0.0) + aReturn.getOrDefault(
                                                                   Method.CORRELATION2, 0.0) + aReturn.getOrDefault(
                                                                   Method.CORRELATION3, 0.0);
                                                           final Double lastPrice = pc.getData()
                                                                                      .get(1)
                                                                                      .get(pc.getData()
                                                                                             .get(1)
                                                                                             .size() - 1);
                                                           return aValue > 0.0;
                                                         })*/
                                                         /* .sorted((t1, t2) -> {
                                                            Map<Method, Double> aReturn = t1.getDollarReturn();
                                                            Double aValue =
                                                                aReturn.getOrDefault(Method.CORRELATION, 0.0) + aReturn
                                                                .getOrDefault(
                                                                    Method.CORRELATION2, 0.0) + aReturn.getOrDefault(
                                                                    Method.CORRELATION3, 0.0);
                                                            Map<Method, Double> bReturn = t2.getDollarReturn();
                                                            Double bValue =
                                                                bReturn.getOrDefault(Method.CORRELATION, 0.0) + bReturn
                                                                .getOrDefault(
                                                                    Method.CORRELATION2, 0.0) + bReturn.getOrDefault(
                                                                    Method.CORRELATION3, 0.0);
                                                            if (aValue > bValue) {
                                                              return -1;
                                                            } else if (bValue > aValue) {
                                                              return 1;
                                                            }
                                                            return 0;
                                                          })
                                                          .limit(500)*/
                                                         .sorted((t1, t2) -> {
                                                           Map<Method, Double> c1 = t1.getDollarReturn();
                                                           Double aValue =
                                                               /*c1.getOrDefault(Method.CORRELATION, 0.0) + c1.getOrDefault(
                                                                   Method.CORRELATION2, 0.0) +
                                                                   */c1.getOrDefault(Method.CORRELATION3, 0.0);
                                                           Map<Method, Double> c2 = t2.getDollarReturn();
                                                           Double bValue =
                                                              /* c2.getOrDefault(Method.CORRELATION, 0.0) + c2.getOrDefault(
                                                                   Method.CORRELATION2, 0.0) +
                                                                   */c2.getOrDefault(Method.CORRELATION3, 0.0);
                                                           if (aValue > bValue) {
                                                             return -1;
                                                           } else if (bValue > aValue) {
                                                             return 1;
                                                           }
                                                           return 0;
                                                         })
                                                         .limit(100)
                                                         .collect(Collectors.toList());
    predictions.setPredictionCharts(filteredList);
    logger.debug("Updated with {} predictions : filtered {}", predictionCharts.size(), filteredList.size());
    Arrays.stream(Method.values())
          .filter(method -> !method.equals(Method.ALL))
          .forEach(method -> {
            OptionalDouble maeAve = predictionCharts.stream()
                                                    .filter(pc -> pc.getMae() != null && pc.getMae()
                                                                                           .get(method) != null)
                                                    .mapToDouble(pc -> pc.getMae()
                                                                         .get(method))
                                                    .average();
            predictions.getMaeAverage()
                       .put(method, maeAve.orElse(0.0));

            OptionalDouble mseAvg = predictionCharts.stream()
                                                    .filter(pc -> pc.getMse() != null && pc.getMse()
                                                                                           .get(method) != null)
                                                    .mapToDouble(pc -> pc.getMse()
                                                                         .get(method))
                                                    .average();
            predictions.getMseAverage()
                       .put(method, mseAvg.orElse(0.0));

            OptionalDouble cueAverage = predictionCharts.stream()
                                                        .filter(pc -> pc.getCue() != null && pc.getCue()
                                                                                               .get(method) != null)
                                                        .mapToDouble(pc -> pc.getCue()
                                                                             .get(method))
                                                        .average();
            predictions.getCueAverage()
                       .put(method, cueAverage.orElse(0.0));

            OptionalDouble daysAboveAvg = predictionCharts.stream()
                                                          .filter(pc -> pc.getDaysAbove() != null && pc.getDaysAbove()
                                                                                                       .get(method) != null)
                                                          .mapToDouble(pc -> pc.getDaysAbove()
                                                                               .get(method))
                                                          .average();
            predictions.getDaysAboveAverage()
                       .put(method, daysAboveAvg.orElse(0.0));
          });
    return predictions;
  }

  @Override
  public Action getAction() {
    return Action.OVERALL;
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
