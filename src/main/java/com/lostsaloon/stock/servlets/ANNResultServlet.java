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

import static com.lostsaloon.stock.utils.StockAppConstants.NO_OF_TICKER_TO_TEST;

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.google.gson.Gson;
import com.lostsaloon.stock.data.ANNResult;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ANNResultServlet extends HttpServlet {
  private final Logger logger = LogManager.getLogger();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    logger.info(request.getPathInfo());
    response.setContentType("application/json");
    Map<String, String> queryMap = Utils.parseFullUrl(request);

    LocalDate now = LocalDate.now();
    LocalDate startDate = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_BEFORE);
    LocalDate endDate = now.plusDays(StockAppConstants.DAYS_TO_PREDICT_AFTER);

    List<ANNUIResult> allResults = new ArrayList<>();

    try {
      BlackBox<ANNResult> blackBox = DatabaseUtils.getDatabaseBlackBox();
      startDate.datesUntil(endDate)
               .forEach(localDate -> {
                 final List<ANNResult> topPredicted = new ArrayList<>();
                 final List<ANNResult> topActual = new ArrayList<>();
                 final AtomicReference<Double> roi = new AtomicReference<>(0.0);
                 final AtomicReference<Double> maxRoi = new AtomicReference<>(0.0);
                 final ANNResult row = new ANNResult("*", localDate);
                 try {
                   List<ANNResult> annResults = blackBox.fetch(row);
                   logger.info("Fetched {} ANN Results for date: {}", annResults.size(), localDate);
                   if (annResults.size() <= 0) {
                     return;
                   }
                   final AtomicInteger rank = new AtomicInteger(0);
                   List<ANNResult> predSortedList = annResults.stream()
                                                              .sorted(Comparator.comparing(ANNResult::getPredicted)
                                                                                .reversed())
                                                              .map(annResult -> {
                                                                annResult.setPredictedRank(rank.incrementAndGet());
                                                                return annResult;
                                                              })
                                                              .collect(Collectors.toList());
                   predSortedList.stream()
                                 .limit(NO_OF_TICKER_TO_TEST)
                                 .forEach(annResult -> {
                                   roi.updateAndGet(aDouble -> aDouble + annResult.getActual());
                                   topPredicted.add(annResult);
                                 });
                   rank.set(0);
                   List<ANNResult> actualSortedList = annResults.stream()
                                                                .sorted(Comparator.comparing(ANNResult::getActual)
                                                                                  .reversed())
                                                                .map(annResult -> {
                                                                  annResult.setActualRank(rank.incrementAndGet());
                                                                  return annResult;
                                                                })
                                                                .collect(Collectors.toList());
                   actualSortedList.stream()
                                   .limit(NO_OF_TICKER_TO_TEST)
                                   .forEach(annResult -> {
                                     maxRoi.updateAndGet(aDouble -> aDouble + annResult.getActual());
                                     topActual.add(annResult);
                                   });
                 } catch (BlackBoxException e) {
                   logger.catching(e);
                 }
                 final List<String> match = topPredicted.stream()
                                                        .filter(annResult -> topActual.contains(annResult))
                                                        .map(ANNResult::getTicker)
                                                        .collect(Collectors.toList());
                 ANNUIResult annuiResult = new ANNUIResult(localDate, topPredicted, topActual, match,
                                                           roi.get() / NO_OF_TICKER_TO_TEST, maxRoi.get() / NO_OF_TICKER_TO_TEST);
                 allResults.add(annuiResult);
               });
    } catch (StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    logger.info("Total results: {}", allResults.size());
    allResults.sort(Comparator.comparing(ANNUIResult::getPredictionDate)
                              .reversed());
    new Gson().toJson(allResults, response.getWriter());
    response.getWriter()
            .flush();
  }

  private class ANNUIResult {
    private final LocalDate predictionDate;
    private final List<ANNResult> topPredicted;
    private final List<ANNResult> topActual;
    private final List<String> match;
    private final Double roi;
    private final Double maxRoi;

    public ANNUIResult(LocalDate predictionDate, List<ANNResult> topPredicted, List<ANNResult> topActual, List<String> match,
        Double roi, Double maxRoi) {
      this.predictionDate = predictionDate;
      this.topPredicted = topPredicted;
      this.topActual = topActual;
      this.match = match;
      this.roi = roi;
      this.maxRoi = maxRoi;
    }

    public Double getMaxRoi() {
      return maxRoi;
    }

    public LocalDate getPredictionDate() {
      return predictionDate;
    }

    public Double getRoi() {
      return roi;
    }

    public List<ANNResult> getTopActual() {
      return topActual;
    }

    public List<ANNResult> getTopPredicted() {
      return topPredicted;
    }
  }
}
