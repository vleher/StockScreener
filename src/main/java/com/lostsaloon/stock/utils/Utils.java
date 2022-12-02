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

import jakarta.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.configuration2.XMLConfiguration;
import org.apache.commons.configuration2.builder.fluent.Configurations;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Utils {

  public static final String END_OF_MARKET = "17:00:00";
  public static final String KEY_SEPARATOR = ":";
  public static final String MIDNIGHT = "23:59:59";
  public static final String START_OF_MARKET = "09:00:00";
  private static final String PAIR_REGEX = "[(),]";
  private static final Object lockObject = new Object();
  private static final Logger logger = LogManager.getLogger();
  private static XMLConfiguration configuration;

  public static XMLConfiguration getAppConfiguration() throws ConfigurationException {
    if (configuration == null) {
      synchronized (lockObject) {
        if (configuration == null) {
          configuration = new Configurations().xml("configuration.xml");
        }
      }
    }
    return configuration;
  }

  public static Instant getInstantAtTime(Instant instant, String timeString) {
    if (StringUtils.isBlank(timeString)) {
      return instant;
    }

    LocalDate localDate = LocalDate.ofInstant(instant, ZoneOffset.UTC);
    return getInstantAtTime(localDate, timeString);
  }

  public static Instant getInstantAtTime(LocalDate localDate, String timeString) {
    String[] t = timeString.concat(":00:00:00")
                           .split(":");
    return localDate.atTime(Integer.parseInt(t[0]), Integer.parseInt(t[1]), Integer.parseInt(t[2]))
                    .toInstant(ZoneOffset.UTC);
  }

  public static Pair<String, String> getPairFromString(String pairString) {
    final Optional<String> leftTicker = Arrays.stream(pairString.split(PAIR_REGEX))
                                              .skip(1)
                                              .findFirst();
    final Optional<String> rightTicker = Arrays.stream(pairString.split(PAIR_REGEX))
                                               .skip(2)
                                               .findFirst();

    return new ImmutablePair<>(leftTicker.orElse(""), rightTicker.orElse(""));
  }

  public static Map<String, String> parseFullUrl(HttpServletRequest req) throws IOException {
    String pathAfterContext = req.getRequestURI()
                                 .substring(req.getContextPath()
                                               .length() + req.getServletPath()
                                                              .length() + 1);

    Map<String, String> requestMap = new HashMap<>();

    int count = 0;
    for (String val : pathAfterContext.split("/")) {
      requestMap.put(count + "", URLDecoder.decode(val, StandardCharsets.UTF_8));
      count++;
    }

    String query = req.getQueryString();
    if (StringUtils.isNotBlank(query)) {
      for (String val : query.split("&")) {
        String[] keyVal = val.split("=");
        requestMap.put(URLDecoder.decode(keyVal[0], StandardCharsets.UTF_8), URLDecoder.decode(keyVal[1], StandardCharsets.UTF_8));
      }
    }

    StringBuilder sb = new StringBuilder();

    BufferedReader buffReader = req.getReader();
    if (buffReader != null) {
      String nextLine = buffReader.readLine();
      while (nextLine != null) {
        sb.append(nextLine);
        nextLine = buffReader.readLine();
      }
    }
    requestMap.put("postdata", URLDecoder.decode(sb.toString(), StandardCharsets.UTF_8));

    return requestMap;
  }
}
