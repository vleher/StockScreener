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

package com.lostsaloon.stock.jobs.relation;

import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.Utils;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.math3.stat.correlation.PearsonsCorrelation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

public class CalculateRelationTest {
  private final Logger logger = LogManager.getLogger();

  private static Stream<Arguments> calculateCorrelation() {
    return Stream.of(Arguments.of("CLRBZ", 3, LocalDate.parse("2021-03-26")),
                     Arguments.of("PRQR", 3, LocalDate.parse("2021-03-26")),
                     Arguments.of("KOSS", 3, LocalDate.parse("2021-03-26")));
  }

  @ParameterizedTest
  @MethodSource
  public void calculateCorrelation(String ticker, int days, LocalDate predictionDate)
      throws ConfigurationException, StockApplicationException, BlackBoxException {
    // get left daily ticker
    final List<DailyTicker> queryOne = new ArrayList<>();
    final List<Pair<Double, String>> corrs = new ArrayList<>();
    predictionDate.minusDays(days)
                  .datesUntil(predictionDate)
                  .forEach(localDate -> {
                    queryOne.add(new DailyTicker(ticker, Utils.getInstantAtTime(localDate, Utils.END_OF_MARKET)));
                  });
    List<DailyTicker> dtOne = DatabaseUtils.<DailyTicker>getDatabaseBlackBox().fetch(queryOne);
    logger.info("DT One: {}", dtOne);
    DatabaseUtils.getTickerList()
                 .forEach(t -> {
                   final List<DailyTicker> queryTwo = new ArrayList<>();
                   predictionDate.minusDays(days)
                                 .datesUntil(predictionDate)
                                 .forEach(localDate -> {
                                   queryTwo.add(new DailyTicker(t, Utils.getInstantAtTime(localDate, Utils.END_OF_MARKET)));
                                 });
                   List<DailyTicker> dtTwo = new ArrayList<>();
                   try {
                     dtTwo = DatabaseUtils.<DailyTicker>getDatabaseBlackBox().fetch(queryTwo);
                   } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
                     logger.catching(e);
                   }
                   //                   logger.info("DTTwo : {}", dtTwo);
                   Double correlation = correlation(dtOne, dtTwo);
                   if (!correlation.isNaN()) {
                     corrs.add(new ImmutablePair<>(correlation, t));
                   }
                   //                   logger.info("{}:{}:{}", ticker, t, correlation);
                 });

    final List<Pair<Double, String>> sortedCorrs = corrs.stream()
                                                        .sorted(Comparator.comparing(Pair::getLeft, Comparator.reverseOrder()))
                                                        .limit(15)
                                                        .collect(Collectors.toList());

    sortedCorrs.forEach(pair -> logger.info("{} : {} : {}: {}", ticker, pair.getRight(), days, pair.getLeft()));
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
}
