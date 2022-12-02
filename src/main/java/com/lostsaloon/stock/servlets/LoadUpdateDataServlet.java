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
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob.Action;
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.Utils;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LoadUpdateDataServlet extends HttpServlet {

  private final Logger logger = LogManager.getLogger();

  protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
    logger.info(request.getPathInfo());
    response.setContentType("application/json");

    Map<String, String> queryMap = Utils.parseFullUrl(request);
    logger.info(queryMap);
    switch (queryMap.get("0")) {
      case "all":
        List<StatusUpdate> statusUpdateList = convertForJson(getAllTickerUpdates());
        logger.debug("writing status update list: {}", statusUpdateList.size());
        new Gson().toJson(statusUpdateList, response.getWriter());
        break;
      default:
        logger.info("Request ignored: {} : {}", request.getPathInfo(), queryMap);
        break;
    }
    response.getWriter()
            .flush();
  }

  private List<StatusUpdate> convertForJson(List<JobUpdateStatus> allTickerUpdates) {
    Map<String, StatusUpdate> results = new HashMap<>();
    logger.debug("converting {} tickers to json", allTickerUpdates.size());
    allTickerUpdates.forEach(ts -> {
      StatusUpdate statusUpdate = results.get(ts.getSymbol());
      if (statusUpdate == null) {
        statusUpdate = new StatusUpdate(ts.getSymbol());
      }
      switch (ts.getAction()) {
        case FETCH:
          statusUpdate.setLastFetchUpdate(ts.getLastUpdate());
          break;
        case CP_PREDICTION:
          statusUpdate.setLastPredictionUpdate(ts.getLastUpdate());
          break;
        case ACCURACY:
          statusUpdate.setLastAccuracyUpdate(ts.getLastUpdate());
          break;
        case UI:
          statusUpdate.setLastChartUpdate(ts.getLastUpdate());
        default:
          break;
      }
      results.put(ts.getSymbol(), statusUpdate);
    });
    logger.debug("converted {} tickers to json", results.size());
    List<StatusUpdate> updates = new ArrayList<>(results.values());
    updates.sort(Comparator.comparing(StatusUpdate::getLastFetchUpdate));
    return new ArrayList<>(updates);
  }

  private List<JobUpdateStatus> getAllTickerUpdates() {
    try {
      final BlackBox<JobUpdateStatus> blackbox = DatabaseUtils.getDatabaseBlackBox();
      List<String> tickerList = DatabaseUtils.getTickerList();
      final List<JobUpdateStatus> jobUpdateStatusList = new ArrayList<>();
      tickerList.forEach(s -> {
        jobUpdateStatusList.add(new JobUpdateStatus(s, Action.FETCH, Method.ALL));
        jobUpdateStatusList.add(new JobUpdateStatus(s, Action.UI, Method.ALL));
      });
      return blackbox.fetch(jobUpdateStatusList);
    } catch (ConfigurationException | StockApplicationException | BlackBoxException e) {
      logger.catching(e);
    }

    return Collections.emptyList();
  }

  protected void doPost(HttpServletRequest request, HttpServletResponse response) {

  }

  private class StatusUpdate {

    private String symbol;
    private Instant lastFetchUpdate = Instant.EPOCH;
    private Instant lastPredictionUpdate = Instant.EPOCH;
    private Instant lastAccuracyUpdate = Instant.EPOCH;
    private Instant lastChartUpdate = Instant.EPOCH;

    public StatusUpdate(String symbol) {
      this.symbol = symbol;
    }

    public Instant getLastAccuracyUpdate() {
      return lastAccuracyUpdate;
    }

    public void setLastAccuracyUpdate(Instant lastAccuracyUpdate) {
      this.lastAccuracyUpdate = lastAccuracyUpdate;
    }

    public Instant getLastChartUpdate() {
      return lastChartUpdate;
    }

    public void setLastChartUpdate(Instant lastChartUpdate) {
      this.lastChartUpdate = lastChartUpdate;
    }

    public Instant getLastFetchUpdate() {
      return lastFetchUpdate;
    }

    public void setLastFetchUpdate(Instant lastFetchUpdate) {
      this.lastFetchUpdate = lastFetchUpdate;
    }

    public Instant getLastPredictionUpdate() {
      return lastPredictionUpdate;
    }

    public void setLastPredictionUpdate(Instant lastPredictionUpdate) {
      this.lastPredictionUpdate = lastPredictionUpdate;
    }

    public String getSymbol() {
      return symbol;
    }

    public void setSymbol(String symbol) {
      this.symbol = symbol;
    }
  }
}
