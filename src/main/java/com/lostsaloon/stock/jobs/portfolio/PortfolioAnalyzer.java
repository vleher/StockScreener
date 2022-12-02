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

package com.lostsaloon.stock.jobs.portfolio;

import com.lostsaloon.stock.data.AnalyzedData;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.PredictedTicker;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob;
import com.lostsaloon.stock.utils.DatabaseUtils;
import com.lostsaloon.stock.utils.StockAppConstants;
import com.lostsaloon.stock.utils.Utils;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class PortfolioAnalyzer extends AbstractJob {

  private final Logger logger = LogManager.getLogger();

  protected PortfolioAnalyzer(String ticker) {
    setTicker(ticker);
  }

  public static PortfolioAnalyzer getJob(String ticker, Method method) {
    switch (method) {
      case PREVIOUS_DAY:
        return new PreviousDayPortfolioAnalyzer(ticker);
      case CORRELATION:
        return new CorrelationOnePortfolioAnalyzer(ticker);
      case CORRELATION2:
        return new CorrelationTwoPortfolioAnalyzer(ticker);
      case CORRELATION3:
        return new CorrelationThreePortfolioAnalyzer(ticker);
    }
    return null;
  }

  @Override
  public String call() {
    logger.traceEntry("Starting portfolio analyzer");
    try {
      final long startTime = System.nanoTime();
      final String ticker = getTicker();
      if (StringUtils.isNotBlank(ticker)) {
        logger.debug("Analyzing {} portfolio of ticker {}", getMethod(), ticker);
        AnalyzedData analyzedData = analyzeTicker(ticker);
        if (analyzedData != null) {
          try {
            DatabaseUtils.getDatabaseBlackBox()
                         .update(analyzedData);
            DatabaseUtils.getDatabaseBlackBox()
                         .update(new JobUpdateStatus(ticker, getAction(), getMethod(), Instant.now()));
          } catch (StockApplicationException | ConfigurationException e) {
            logger.catching(e);
          }
        }
        final long endTime = System.nanoTime();
        logger.info("Updated {} portfolio analysis for {} in {} secs", getMethod(), ticker, (endTime - startTime) / 1e9);
      }
    } catch (Exception e) {
      logger.catching(e);
    }
    logger.traceExit("Finished portfolio analyzer");
    getCompletableFuture().complete(getName());
    return getName();
  }

  protected AnalyzedData analyzeTicker(String ticker) {
    LocalDate now = LocalDate.now();
    List<PredictedTicker> predictedTickers = getPredictedTickers(ticker, now);
    double lastKnownClosePrice = getLastKnownClosePrice(predictedTickers);

    OptionalDouble closePriceAverage = getClosePriceAverage(now, predictedTickers);
    return calculateAnalyzedData(ticker, lastKnownClosePrice, closePriceAverage.orElse(0.0));
  }

  @Override
  public Action getAction() {
    return Action.PORTFOLIO;
  }

  protected List<PredictedTicker> getPredictedTickers(String ticker, LocalDate now) {
    List<PredictedTicker> predictedTickerList = now.minusDays(StockAppConstants.DAYS_TO_PREDICT_AFTER)
                                                   .datesUntil(now.plusDays(StockAppConstants.DAYS_TO_PREDICT_AFTER))
                                                   .map(localDate -> new PredictedTicker(ticker, getMethod(),
                                                                                         Utils.getInstantAtTime(localDate,
                                                                                                                Utils.MIDNIGHT)))
                                                   .collect(Collectors.toList());
    return fetchPredictedTicker(predictedTickerList).stream()
                                                    .filter(predictedTicker -> predictedTicker.getMethod()
                                                                                              .equals(getMethod()))
                                                    .sorted(Comparator.comparing(PredictedTicker::getPredictedDate))
                                                    .collect(Collectors.toList());
  }

  protected double getLastKnownClosePrice(List<PredictedTicker> predictedTickers) {
    return predictedTickers.stream()
                           .filter(predictedTicker -> predictedTicker.getActualClosePrice() != null)
                           .mapToDouble(PredictedTicker::getActualClosePrice)
                           .reduce((v, v1) -> v1)
                           .orElse(0.0);
  }

  protected OptionalDouble getClosePriceAverage(LocalDate now, List<PredictedTicker> predictedTickers) {
    Instant nowInstant = Utils.getInstantAtTime(now, Utils.MIDNIGHT);
    return predictedTickers.stream()
                           .filter(predictedTicker -> predictedTicker.getPredictedDate()
                                                                     .isAfter(nowInstant))
                           .filter(predictedTicker -> predictedTicker.getPredictedClosePrice() != null)
                           .mapToDouble(PredictedTicker::getPredictedClosePrice)
                           .average();
  }

  protected AnalyzedData calculateAnalyzedData(String ticker, double lastKnownClosePrice, double average) {
    logger.traceEntry("calculateAnalyzedData: {}:{}:{}", ticker, lastKnownClosePrice, average);
    AnalyzedData analyzedData = new AnalyzedData(ticker, getMethod());
    if (lastKnownClosePrice > 0.0 && average > 0.0) {
      double dollarReturn = getDollarReturn(lastKnownClosePrice, average);
      // calculate returns in percentage
      final double percentageReturn = getPercentageReturn(dollarReturn);
      // calculate how the much the investment should be to make $100
      if (percentageReturn > 0.001) {
        double investAmount = getInvestAmount(percentageReturn);
        analyzedData.setAmountToInvest(investAmount);
      } else {
        analyzedData.setAmountToInvest(0.0);
      }
      logger.debug("{}: {} has a return of {} : {}", getMethod(), ticker, dollarReturn, percentageReturn);
      analyzedData.setDollarReturn(dollarReturn);
      analyzedData.setPercentReturn(percentageReturn * 100);
    } else {
      analyzedData.setDollarReturn(0.0);
      analyzedData.setPercentReturn(0.0);
    }
    return analyzedData;
  }

  protected double getDollarReturn(double lastKnownClosePrice, double multiplierAverage) {
    return ((StockAppConstants.INVESTMENT_AMOUNT / lastKnownClosePrice) * multiplierAverage) - StockAppConstants.INVESTMENT_AMOUNT;
  }

  protected double getPercentageReturn(double dollarReturn) {
    return dollarReturn / StockAppConstants.INVESTMENT_AMOUNT;
  }

  protected double getInvestAmount(double percentageReturn) {
    return StockAppConstants.INVESTMENT_AMOUNT / percentageReturn;
  }

  @Override
  public Integer getJobPriority() {
    return StockAppConstants.PRIORITY_PORTFOLIO;
  }
}
