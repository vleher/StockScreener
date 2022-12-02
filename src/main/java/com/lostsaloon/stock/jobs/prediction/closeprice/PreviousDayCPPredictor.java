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
import com.lostsaloon.stock.data.PredictedTicker;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class PreviousDayCPPredictor extends ClosePricePredictor {

  private final Logger logger = LogManager.getLogger();

  public PreviousDayCPPredictor(String ticker) {
    super(ticker);
  }

  public Method getMethod() {
    return Method.PREVIOUS_DAY;
  }

  @Override
  protected Optional<PredictedTicker> predictClosePrice(String ticker, LocalDate predictionDate) {
    Optional<DailyTicker> previousTicker = Optional.empty();
    int counter = 1;
    while (previousTicker.isEmpty() && counter < 100) {
      previousTicker = fetchDailyTicker(ticker, predictionDate.minusDays(counter++));
    }

    final double predictedClosePrice = previousTicker.isPresent() ? previousTicker.get()
                                                                                  .getEndPrice() : 0.0;
    Pair<String, String> tp = new ImmutablePair<>(ticker, ticker);
    final Set<Pair<String, String>> influenced = Set.of(tp);
    return createPredictedTicker(ticker, predictionDate, predictedClosePrice, influenced);
  }

  @Override
  public Integer getJobPriority() {
    return super.getJobPriority();
  }
}
