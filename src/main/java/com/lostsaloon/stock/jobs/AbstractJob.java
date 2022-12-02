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

package com.lostsaloon.stock.jobs;

import static com.lostsaloon.stock.utils.DatabaseUtils.getTickerData;

import com.dydabo.blackbox.BlackBoxException;
import com.lostsaloon.stock.data.AccuracyData;
import com.lostsaloon.stock.data.AnalyzedData;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.Utils;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class AbstractJob implements Job {
  public static final String SEPARATOR = ":";
  private final Logger logger = LogManager.getLogger();

  private String ticker;
  private CompletableFuture<String> completableFuture = new CompletableFuture<>();

  protected List<AccuracyData> fetchAccuracyData(AccuracyData accuracyData) {
    logger.traceEntry();
    try {
      return DatabaseUtils.<AccuracyData>getDatabaseBlackBox().fetch(accuracyData);
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    return Collections.emptyList();
  }

  protected List<AccuracyData> fetchAccuracyData(List<AccuracyData> queryList) {
    logger.traceEntry();
    try {
      return DatabaseUtils.<AccuracyData>getDatabaseBlackBox().fetch(queryList);
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    return Collections.emptyList();
  }

  protected List<AnalyzedData> fetchAnalyzedData(AnalyzedData analyzedData) {
    logger.traceEntry();
    try {
      return DatabaseUtils.<AnalyzedData>getDatabaseBlackBox().fetch(analyzedData);
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    return Collections.emptyList();
  }

  protected List<AnalyzedData> fetchAnalyzedData(List<AnalyzedData> analyzedData) {
    logger.traceEntry();
    try {
      return DatabaseUtils.<AnalyzedData>getDatabaseBlackBox().fetch(analyzedData);
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    return Collections.emptyList();
  }

  protected List<DailyTicker> fetchDailyTicker(String ticker, LocalDate endDate, int numDataPoints) {
    logger.traceEntry();
    final LocalDate fromDate = endDate.minusDays(numDataPoints * 3L);
    List<DailyTicker> dailyTickerList = fromDate.datesUntil(endDate)
                                                .map(localDate -> {
                                                  DailyTicker dailyTicker = new DailyTicker(ticker);
                                                  dailyTicker.setCurrentDateTime(
                                                      Utils.getInstantAtTime(localDate, Utils.END_OF_MARKET));
                                                  return dailyTicker;
                                                })
                                                .collect(Collectors.toList());
    logger.debug("{}:{} : Query : {}", ticker, endDate, dailyTickerList);
    try {
      List<DailyTicker> dailyTickers = DatabaseUtils.<DailyTicker>getDatabaseBlackBox().fetch(dailyTickerList)
                                                                                       .stream()
                                                                                       .sorted(Comparator.comparing(
                                                                                           DailyTicker::getCurrentDateTime)
                                                                                                         .reversed())
                                                                                       .limit(numDataPoints)
                                                                                       .collect(Collectors.toList());
      return dailyTickers;
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    return Collections.emptyList();
  }

  protected Optional<DailyTicker> fetchDailyTicker(String ticker, LocalDate localDate) {
    logger.traceEntry();
    DailyTicker dailyTicker = new DailyTicker(ticker);
    dailyTicker.setCurrentDateTime(Utils.getInstantAtTime(localDate, Utils.END_OF_MARKET));
    List<DailyTicker> dtList = new ArrayList<>();
    try {
      dtList = DatabaseUtils.<DailyTicker>getDatabaseBlackBox().fetch(dailyTicker);
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    if (dtList.isEmpty()) {
      return Optional.empty();
    }

    return Optional.of(dtList.get(0));
  }

  protected List<JobUpdateStatus> fetchJobUpdateStatus(JobUpdateStatus status) {
    logger.traceEntry("{}", getName());
    try {
      return DatabaseUtils.<JobUpdateStatus>getDatabaseBlackBox().fetch(status);
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    return Collections.emptyList();
  }

  public String getName() {
    return getAction() + SEPARATOR + getMethod() + SEPARATOR + getTicker();
  }

  public String getTicker() {
    return ticker;
  }

  public void setTicker(String ticker) {
    this.ticker = ticker;
  }

  protected List<PredictedTicker> fetchPredictedTicker(PredictedTicker predictedTicker) {
    return fetchPredictedTicker(Collections.singletonList(predictedTicker));
  }

  protected List<PredictedTicker> fetchPredictedTicker(List<PredictedTicker> predictedTickers) {
    logger.traceEntry();
    try {
      return DatabaseUtils.<PredictedTicker>getDatabaseBlackBox().fetch(predictedTickers);
    } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
      logger.catching(e);
    }
    return Collections.emptyList();
  }

  public CompletableFuture<String> getCompletableFuture() {
    return completableFuture;
  }

  @Override
  public void setCompletableFuture(CompletableFuture<String> completableFuture) {
    this.completableFuture = completableFuture;
  }

  protected List<DailyTicker> getDailyTickers(String ticker, LocalDate predictionDate, int dataPoints) {
    logger.traceEntry("Getting tickers: {} : {}, {}", ticker, predictionDate, dataPoints);
    List<DailyTicker> dailyTickers = new ArrayList<>();
    int counter = 0;
    while (dailyTickers.size() < dataPoints && (counter < dataPoints * 3)) {
      final String rightKey = ticker + SEPARATOR + Utils.getInstantAtTime(predictionDate.minusDays(counter), Utils.END_OF_MARKET);
      if (getTickerData().get(rightKey) != null) {
        dailyTickers.add(getTickerData().get(rightKey));
      }
      counter++;
    }
    dailyTickers.sort(Comparator.comparing(DailyTicker::getCurrentDateTime));
    logger.debug("{} : {} : {} => {}", ticker, predictionDate, dataPoints, dailyTickers);
    return dailyTickers;
  }

  @Override
  public int hashCode() {
    return Objects.hash(getName());
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof AbstractJob)) {
      return false;
    }
    final AbstractJob that = (AbstractJob) o;
    return getName().equals(that.getName());
  }

  public enum Action {
    FETCH, STOCK_LIST, CP_PREDICTION, ACCURACY, PORTFOLIO, DATA_LOAD, UI, OVERALL, METRICS, ANN
  }

  public enum Method {
    ALL, PREVIOUS_DAY, CORRELATION, CORRELATION2, CORRELATION3, ANN
  }
}
