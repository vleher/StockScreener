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

package com.lostsaloon.stock.servlets;

import com.dydabo.blackbox.BlackBoxException;
import com.google.gson.Gson;
import com.lostsaloon.stock.data.TickerAnalysis;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class MetricsServlet extends HttpServlet {
  private final Logger logger = LogManager.getLogger();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    logger.info(request.getPathInfo());
    response.setContentType("application/json");
    Map<String, String> queryMap = Utils.parseFullUrl(request);

    try {
      List<TickerAnalysis> queryList = new ArrayList<>();
      LocalDate now = LocalDate.now();
      final LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
      DatabaseUtils.getTickerList()
                   .forEach(s -> {
                     startDate.datesUntil(now)
                              .forEach(localDate -> queryList.add(
                                  new TickerAnalysis(s, Utils.getInstantAtTime(localDate, Utils.MIDNIGHT))));
                   });
      List<TickerAnalysis> tickerData = DatabaseUtils.<TickerAnalysis>getDatabaseBlackBox()
                                                     .fetch(queryList);
      logger.debug("fetched {} rows from DB", tickerData.size());
      final OptionalDouble topAverage = tickerData.stream()
                                                  .filter(tickerAnalysis -> tickerAnalysis.getPercentChange() > 1.10)
                                                  .mapToDouble(t -> Double.parseDouble((String) t.getMetrics()
                                                                                                 .get("CV")))
                                                  .average();
      final OptionalDouble lowAverage = tickerData.stream()
                                                  .filter(tickerAnalysis -> tickerAnalysis.getPercentChange() <= 1.10)
                                                  .mapToDouble(tickerAnalysis -> Double.parseDouble(
                                                      (String) tickerAnalysis.getMetrics()
                                                                             .get("CV")))
                                                  .average();
      logger.info("The CV top average: {} and lower average: {} : Diff : {}", topAverage.orElse(0.0), lowAverage.orElse(0.0),
                  topAverage.orElse(0.0) - lowAverage.orElse(0.0));
      List<TickerAnalysis> displayedData = tickerData.stream()
                                                     .filter(tickerAnalysis -> tickerAnalysis.getPercentChange() > 1.10)
                                                     .sorted(Comparator.comparing(TickerAnalysis::getPercentChange)
                                                                       .reversed())
                                                     .collect(Collectors.toList());

      logger.debug("found {} ticker data with analysed metrics.  displaying {} rows", tickerData.size(), displayedData.size());
      new Gson().toJson(displayedData, response.getWriter());
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }

    response.getWriter()
            .flush();
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {

  }
}
