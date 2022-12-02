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

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.google.gson.Gson;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.Utils;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class TickerChartServlet extends HttpServlet {
  private final Logger logger = LogManager.getLogger();

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    logger.info(request.getPathInfo());
    response.setContentType("application/json");
    Map<String, String> queryMap = Utils.parseFullUrl(request);

    String ticker = queryMap.get("0");
    try {
      BlackBox<DailyTicker> blackBox = DatabaseUtils.getDatabaseBlackBox();
      List<DailyTicker> dailyTickers = blackBox.fetch(new DailyTicker(ticker));

      final List<Double> endPrice = new ArrayList<>();
      final List<String> labels = new ArrayList<>();
      final List<Double> highPrice = new ArrayList<>();
      final List<Long> volume = new ArrayList<>();
      dailyTickers.stream()
                  .sorted(Comparator.comparing(DailyTicker::getCurrentDateTime))
                  .forEach(dailyTicker -> {
                    final SimpleDateFormat formatter = new SimpleDateFormat("MM/dd");
                    String cDate = formatter.format(Date.from(dailyTicker.getCurrentDateTime()));
                    labels.add(cDate);
                    endPrice.add(dailyTicker.getEndPrice());
                    highPrice.add(dailyTicker.getHighPrice());
                    volume.add(dailyTicker.getVolume());
                  });

      new Gson().toJson(new DailyTickerChart(ticker, labels, endPrice, highPrice, volume), response.getWriter());
    } catch (StockApplicationException | ConfigurationException | BlackBoxException e) {
      logger.catching(e);
    }
    response.getWriter()
            .flush();
  }

  private class DailyTickerChart {
    private final String symbol;
    private final List<String> labels;
    private final List<List<Double>> data = new ArrayList<>();

    public DailyTickerChart(String symbol, List<String> labels, List<Double> endPrice, List<Double> highPrice, List<Long> volume) {
      this.symbol = symbol;
      this.labels = labels;

      data.add(endPrice);
      data.add(highPrice);
      //      data.add(volume);
    }
  }
}
