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

package com.lostsaloon.stock.servlets;

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.google.gson.Gson;
import com.lostsaloon.stock.data.PredictionChart;
import com.lostsaloon.stock.data.Predictions;
import com.lostsaloon.stock.data.RelationData;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.Utils;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PredictionServlet extends HttpServlet {

  private final Logger logger = LogManager.getLogger();

  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
    logger.info(request.getPathInfo());
    response.setContentType("application/json");
    Map<String, String> queryMap = Utils.parseFullUrl(request);

    String symbol = queryMap.get("0");
    if (queryMap.get("1")
                .equals("chart")) {
      try {
        if (symbol.equals("*") || symbol.equals("undefined")) {
          List<Predictions> predictions = DatabaseUtils.<Predictions>getDatabaseBlackBox().fetch(new Predictions());
          logger.debug("Updated predictions with global stats");
          new Gson().toJson(predictions.get(0), response.getWriter());
        } else {
          BlackBox<PredictionChart> chartBlackBox = DatabaseUtils.getDatabaseBlackBox();
          List<PredictionChart> charts = chartBlackBox.fetch(new PredictionChart(symbol));
          List<RelationData> rdList = DatabaseUtils.<RelationData>getDatabaseBlackBox().fetch(new RelationData(symbol));
          if (!rdList.isEmpty()) {
            List<ImmutablePair<String, Double>> related = rdList.get(0)
                                                                .getRelated();
            List<PredictionChart> queryList = related.stream()
                                                     .map(s -> new PredictionChart(s.getLeft()))
                                                     .collect(Collectors.toList());
            List<PredictionChart> pcList = chartBlackBox.fetch(queryList);
            charts.addAll(pcList);
          }

          Predictions predictions = new Predictions();
          predictions.setPredictionCharts(charts);
          new Gson().toJson(predictions, response.getWriter());
        }
      } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
        logger.catching(e);
      }
    }
    response.getWriter()
            .flush();
  }

  protected void doPost(HttpServletRequest request, HttpServletResponse response) {

  }
}
