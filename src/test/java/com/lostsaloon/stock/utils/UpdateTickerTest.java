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

package com.lostsaloon.stock.utils;

import com.lostsaloon.stock.jobs.AbstractJob.Method;
import com.lostsaloon.stock.jobs.analysis.AccuracyCalculator;
import com.lostsaloon.stock.jobs.fetch.FinnHubTickerProvider;
import com.lostsaloon.stock.jobs.load.ReloadDailyTickerData;
import com.lostsaloon.stock.jobs.portfolio.PortfolioAnalyzer;
import com.lostsaloon.stock.jobs.prediction.closeprice.ClosePricePredictor;
import com.lostsaloon.stock.jobs.ui.OverallDataPredictionJob;
import com.lostsaloon.stock.jobs.ui.PredictionChartGenerator;
import java.util.Arrays;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

public class UpdateTickerTest {
  private static final Logger logger = LogManager.getLogger();

  @AfterAll
  static void afterAll() {
    new OverallDataPredictionJob().call();
  }

  @BeforeAll
  static void beforeAll() {
    new ReloadDailyTickerData().call();
  }

  private static Stream<Arguments> updateTicker() {
    //    return DatabaseUtils.getTickerList()
    //                        .stream()
    //                        .map(Arguments::arguments);
    return Arrays.asList("PAND")
                 .stream()
                 .map(Arguments::arguments);
  }

  @ParameterizedTest
  @MethodSource
  public void updateTicker(String ticker) {

    new FinnHubTickerProvider(ticker).call();

    new ReloadDailyTickerData(ticker).call();

    Arrays.stream(Method.values())
          .filter(method -> !method.equals(Method.ALL))
          .forEach(method -> {
            try {
              ClosePricePredictor.getJob(ticker, method)
                                 .call();
            } catch (Exception e) {
              logger.catching(e);
            }
          });

    Arrays.stream(Method.values())
          .filter(method -> !method.equals(Method.ALL))
          .parallel()
          .forEach(method -> {
            try {
              AccuracyCalculator.getJob(ticker, method)
                                .call();
            } catch (Exception e) {
              logger.catching(e);
            }
          });

    Arrays.stream(Method.values())
          .filter(method -> !method.equals(Method.ALL))
          .parallel()
          .forEach(method -> {
            try {
              PortfolioAnalyzer.getJob(ticker, method)
                               .call();
            } catch (Exception e) {
              logger.catching(e);
            }
          });
    new PredictionChartGenerator(ticker).call();
  }
}
