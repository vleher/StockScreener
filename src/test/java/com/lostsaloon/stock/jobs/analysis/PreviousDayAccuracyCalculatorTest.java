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

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PreviousDayAccuracyCalculatorTest {

  private PreviousDayAccuracyCalculator testInstance;

  private static Stream<Arguments> calculateDaysHigher() {
    List<List<PredictedTicker>> samples = getSampleData();
    return Stream.of(Arguments.of(samples.get(0), 0.0), Arguments.of(samples.get(1), 0.0), Arguments.of(samples.get(2), 1.0));
  }

  private static List<List<PredictedTicker>> getSampleData() {
    List<List<PredictedTicker>> samples = new ArrayList<>();
    samples.add(Collections.emptyList());
    final List<PredictedTicker> ptOne = IntStream.range(1, 10)
                                                 .mapToObj(i -> {
                                                   final PredictedTicker p = new PredictedTicker("t" + i, Method.CORRELATION,
                                                                                                 Instant.now());
                                                   p.setActualClosePrice((double) i);
                                                   p.setPredictedClosePrice((double) (i * 2));
                                                   return p;
                                                 })
                                                 .collect(Collectors.toList());

    final List<PredictedTicker> ptTwo = IntStream.range(100, 107)
                                                 .mapToObj(i -> {
                                                   final PredictedTicker p = new PredictedTicker("t", Method.CORRELATION,
                                                                                                 Instant.now());
                                                   p.setActualClosePrice((double) i);
                                                   p.setPredictedClosePrice((double) (i / 2));
                                                   return p;
                                                 })
                                                 .collect(Collectors.toList());
    samples.add(ptOne);
    samples.add(ptTwo);
    return samples;
  }

  private static Stream<Arguments> calculateMeanAbsoluteError() {
    List<List<PredictedTicker>> samples = getSampleData();
    return Stream.of(Arguments.of(samples.get(0), 0.0), Arguments.of(samples.get(1), 1.0), Arguments.of(samples.get(2), 0.5));
  }

  private static Stream<Arguments> calculateMeanSquaredError() {
    List<List<PredictedTicker>> samples = getSampleData();
    return Stream.of(Arguments.of(samples.get(0), 0.0), Arguments.of(samples.get(1), 5.0), Arguments.of(samples.get(2), 25.965));
  }

  @ParameterizedTest
  @MethodSource
  void calculateDaysHigher(List<PredictedTicker> tickerList, double expected) {
    Double actual = testInstance.calculateDaysHigher(tickerList);
    assertTrue(Math.abs(expected - actual) <= 0.01, "Actual value is " + actual);
  }

  @ParameterizedTest
  @MethodSource
  void calculateMeanAbsoluteError(List<PredictedTicker> tickerList, double expected) {
    Double actual = testInstance.calculateMeanAbsoluteError(tickerList);
    assertTrue(Math.abs(expected - actual) <= 0.01, "Actual value is " + actual);
  }

  @ParameterizedTest
  @MethodSource
  void calculateMeanSquaredError(List<PredictedTicker> tickerList, double expected) {
    Double actual = testInstance.calculateMeanSquaredError(tickerList);
    assertTrue(Math.abs(expected - actual) <= 0.01, "Actual value is " + actual);
  }

  @Test
  void call() {
  }

  @Test
  void getJob() {
  }

  @BeforeEach
  void setUp() {
    testInstance = new PreviousDayAccuracyCalculator("dummy");
  }

  @AfterEach
  void tearDown() {
  }
}
