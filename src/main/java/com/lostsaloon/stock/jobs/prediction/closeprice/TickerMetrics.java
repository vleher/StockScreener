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

package com.lostsaloon.stock.jobs.prediction.closeprice;

import com.lostsaloon.stock.data.DailyTicker;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

public class TickerMetrics {
  private String ticker;
  private List<DailyTicker> dailyTickers;
  private double simpleMovingAverage;
  private double weightedMovingAverage;
  private double upperBand;
  private double lowerBand;
  private double bandWidth;
  private double endPriceMomentum;
  private double highPriceMomentum;
  private double openPriceMomentum;
  private double macd;
  private double atr;
  private double volumeMomentum;
  private double lowPriceMomentum;
  private double rateOfChange;
  private double relativeStrengthIndicator;

  public TickerMetrics(String ticker, List<DailyTicker> dailyTickers) {
    this.ticker = ticker;
    this.dailyTickers = dailyTickers;
    calculateMetrics();
  }

  private void calculateMetrics() {
    OptionalDouble average = dailyTickers.stream()
                                         .filter(dailyTicker -> dailyTicker.getEndPrice() != null)
                                         .mapToDouble(DailyTicker::getEndPrice)
                                         .average();
    simpleMovingAverage = average.orElse(0.0);

    OptionalDouble deviation = dailyTickers.stream()
                                           .filter(dailyTicker -> dailyTicker.getEndPrice() != null)
                                           .mapToDouble(dailyTicker -> {
                                             double v = dailyTicker.getEndPrice() - simpleMovingAverage;
                                             return v * v;
                                           })
                                           .average();
    upperBand = simpleMovingAverage + (2 * Math.sqrt(deviation.orElse(0.0)));
    lowerBand = simpleMovingAverage - (2 * Math.sqrt(deviation.orElse(0.0)));

    bandWidth = upperBand - lowerBand;

    double sum = 0;
    int total = 0;
    int size = dailyTickers.size();
    for (int i = 0; i < size; i++) {
      Double endPrice = dailyTickers.get(i)
                                    .getEndPrice();
      if (endPrice != null) {
        sum += endPrice * (size - i);
        total += i + 1;
      }
    }
    weightedMovingAverage = sum / total;

    if (dailyTickers.size() > 0) {
      DailyTicker lastTicker = dailyTickers.get(dailyTickers.size() - 1);
      DailyTicker firstTicker = dailyTickers.get(0);
      if (lastTicker.getEndPrice() != null && firstTicker.getEndPrice() != null) {
        endPriceMomentum = (lastTicker.getEndPrice() / firstTicker.getEndPrice());
        if (firstTicker.getVolume() > 0) {
          volumeMomentum = lastTicker.getVolume() / firstTicker.getVolume();
        }
        if (lastTicker.getHighPrice() != null) {
          highPriceMomentum = lastTicker.getHighPrice() / firstTicker.getHighPrice();
        }
        if (lastTicker.getStartPrice() != null) {
          openPriceMomentum = lastTicker.getStartPrice() / firstTicker.getStartPrice();
        }
        if (lastTicker.getLowPrice() != null) {
          lowPriceMomentum = lastTicker.getLowPrice() / firstTicker.getLowPrice();
        }
      }
    } else {
      endPriceMomentum = 0.0;
      volumeMomentum = 0.0;
      highPriceMomentum = 0.0;
      openPriceMomentum = 0.0;
      lowPriceMomentum = 0.0;
    }

    macd = calculateMACD();
    atr = calculateATR();
    rateOfChange = calculateRateOfChange();
    relativeStrengthIndicator = calculateRSI();
  }

  private double calculateMACD() {
    final int n = dailyTickers.size() / 2;
    final int k = 2 / (n + 1);
    //    ema = (calculateEMA() * (1 - k)) + (closePrice * k);
    return 0;
  }

  private double calculateATR() {
    double sum = 0.0;
    for (int i = 1; i < dailyTickers.size(); i++) {
      DailyTicker dti = dailyTickers.get(i);
      DailyTicker dti1 = dailyTickers.get(i - 1);
      if (dti.getEndPrice() != null && dti1.getEndPrice() != null) {
        final double hl = dti.getHighPrice() - dti.getLowPrice();

        double hc = Math.abs(dti.getHighPrice() - dti1.getEndPrice());
        double lc = Math.abs(dti.getLowPrice() - dti1.getEndPrice());
        final double tr = Math.max(lc, Math.max(hl, hc));
        sum += tr;
      }
    }
    if (dailyTickers.size() > 1) {
      return sum / (dailyTickers.size() - 1);
    }
    return 0.0;
  }

  private double calculateRateOfChange() {
    if (dailyTickers.isEmpty()) {
      return 0.0;
    }
    Double firstEndPrice = Optional.ofNullable(dailyTickers.get(0)
                                                           .getEndPrice())
                                   .orElse(0.0001);
    final Double lastEndPrice = Optional.ofNullable(dailyTickers.get(dailyTickers.size() - 1)
                                                                .getEndPrice())
                                        .orElse(0.0001);

    return (lastEndPrice - firstEndPrice) / firstEndPrice;
  }

  private double calculateRSI() {

    return 0;
  }

  public double getAtr() {
    return atr;
  }

  public void setAtr(double atr) {
    this.atr = atr;
  }

  public double getBandWidth() {
    return bandWidth;
  }

  public void setBandWidth(double bandWidth) {
    this.bandWidth = bandWidth;
  }

  public List<DailyTicker> getDailyTickers() {
    return dailyTickers;
  }

  public void setDailyTickers(List<DailyTicker> dailyTickers) {
    this.dailyTickers = dailyTickers;
  }

  public Double getEndPrice() {
    if (dailyTickers.size() > 0) {
      return dailyTickers.get(dailyTickers.size() - 1)
                         .getEndPrice();
    }
    return 0.0;
  }

  public double getEndPriceMomentum() {
    return endPriceMomentum;
  }

  public void setEndPriceMomentum(double endPriceMomentum) {
    this.endPriceMomentum = endPriceMomentum;
  }

  public Double getFirstHighPrice() {
    if (dailyTickers.size() > 0 && dailyTickers.get(0)
                                               .getHighPrice() != null) {
      return dailyTickers.get(0)
                         .getHighPrice();
    }
    return 0.0;
  }

  public Double getFirstLowPrice() {
    if (dailyTickers.size() > 0 && dailyTickers.get(0)
                                               .getLowPrice() != null) {
      return dailyTickers.get(0)
                         .getLowPrice();
    }
    return 0.0;
  }

  public Double getHighPrice() {
    if (dailyTickers.size() > 0) {
      return dailyTickers.get(dailyTickers.size() - 1)
                         .getHighPrice();
    }
    return 0.0;
  }

  public double getHighPriceMomentum() {
    return highPriceMomentum;
  }

  public void setHighPriceMomentum(double highPriceMomentum) {
    this.highPriceMomentum = highPriceMomentum;
  }

  public Double getLowPrice() {
    if (dailyTickers.size() > 0) {
      return dailyTickers.get(dailyTickers.size() - 1)
                         .getLowPrice();
    }
    return 0.0;
  }

  public double getLowPriceMomentum() {
    return lowPriceMomentum;
  }

  public void setLowPriceMomentum(double lowPriceMomentum) {
    this.lowPriceMomentum = lowPriceMomentum;
  }

  public double getLowerBand() {
    return lowerBand;
  }

  public void setLowerBand(double lowerBand) {
    this.lowerBand = lowerBand;
  }

  public double getMacd() {
    return macd;
  }

  public void setMacd(double macd) {
    this.macd = macd;
  }

  public double getOpenPriceMomentum() {
    return openPriceMomentum;
  }

  public void setOpenPriceMomentum(double openPriceMomentum) {
    this.openPriceMomentum = openPriceMomentum;
  }

  public double getRateOfChange() {
    return rateOfChange;
  }

  public void setRateOfChange(double rateOfChange) {
    this.rateOfChange = rateOfChange;
  }

  public double getRelativeStrengthIndicator() {
    return relativeStrengthIndicator;
  }

  public void setRelativeStrengthIndicator(double relativeStrengthIndicator) {
    this.relativeStrengthIndicator = relativeStrengthIndicator;
  }

  public double getSimpleMovingAverage() {
    return simpleMovingAverage;
  }

  public void setSimpleMovingAverage(double simpleMovingAverage) {
    this.simpleMovingAverage = simpleMovingAverage;
  }

  public String getTicker() {
    return ticker;
  }

  public void setTicker(String ticker) {
    this.ticker = ticker;
  }

  public double getUpperBand() {
    return upperBand;
  }

  public void setUpperBand(double upperBand) {
    this.upperBand = upperBand;
  }

  public double getVolumeMomentum() {
    return volumeMomentum;
  }

  public void setVolumeMomentum(double volumeMomentum) {
    this.volumeMomentum = volumeMomentum;
  }

  public double getWeightedMovingAverage() {
    return weightedMovingAverage;
  }

  public void setWeightedMovingAverage(double weightedMovingAverage) {
    this.weightedMovingAverage = weightedMovingAverage;
  }
}
