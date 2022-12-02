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

package com.lostsaloon.stock.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class UtilsTest {

  private static Stream<Arguments> dateAndInstanceProvider() {
    return Stream.of(arguments(Instant.parse("2020-12-15T23:59:59Z"), Instant.parse("2020-12-15T08:34:15Z"), Utils.MIDNIGHT),
                     arguments(Instant.parse("2020-12-15T17:00:00Z"), Instant.parse("2020-12-15T09:34:15Z"), Utils.END_OF_MARKET),
                     arguments(Instant.parse("2020-12-15T08:34:15Z"), Instant.parse("2020-12-15T08:34:15Z"), ""),
                     arguments(Instant.parse("2020-12-15T08:34:15Z"), Instant.parse("2020-12-15T08:34:15Z"), null),
                     arguments(Instant.parse("2020-12-15T19:23:00Z"), Instant.parse("2020-12-15T08:34:15Z"), "19:23"),
                     arguments(Instant.parse("2020-12-15T19:00:00Z"), Instant.parse("2020-12-15T08:34:15Z"), "19"),
                     arguments(Instant.parse("2020-12-15T00:00:00Z"), Instant.parse("2020-12-15T08:34:15Z"), "0"));
  }

  private static Stream<Arguments> localDateProvider() {
    return Stream.<Arguments>builder().add(
        arguments(Instant.parse("2020-12-15T23:59:59Z"), LocalDate.parse("2020-12-15"), Utils.MIDNIGHT))
                                      .add(arguments(Instant.parse("2020-12-15T17:00:00Z"), LocalDate.parse("2020-12-15"),
                                                     Utils.END_OF_MARKET))
                                      .build();
  }

  @ParameterizedTest
  @MethodSource("dateAndInstanceProvider")
  void getInstantAtTime(Instant expResult, Instant instant, String timeString) {
    assertEquals(expResult, Utils.getInstantAtTime(instant, timeString));
  }

  @ParameterizedTest
  @MethodSource("localDateProvider")
  void getInstantAtTime(Instant expResult, LocalDate localDate, String timeString) {
    assertEquals(expResult, Utils.getInstantAtTime(localDate, timeString));
  }

  @Test
  void getTickerList() {
    List<String> tickerList = DatabaseUtils.getTickerList();
    assertTrue(!tickerList.isEmpty());
  }
}
