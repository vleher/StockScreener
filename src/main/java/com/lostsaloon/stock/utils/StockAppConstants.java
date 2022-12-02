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

public class StockAppConstants {

  public static final int ANN_COMPUTATION_MIN = 60;
  public static final int CORRELATION_DATA_POINTS = 30;
  public static final int DAYS_TO_PREDICT_AFTER = 2;
  public static final int DAYS_TO_PREDICT_BEFORE = 10;
  public static final double END_PRICE_THRESHOLD = 0.1000;
  public static final int FETCH_DATA_HOURS_INTERVAL = 16;
  public static final double INVESTMENT_AMOUNT = 100.0;
  public static final int JOB_TIMEOUT = 180;
  public static final int MAX_DAYS_DATA_TO_FETCH = 30;
  public static final int MAX_DAYS_DATA_TO_KEEP = 90;
  public static final int NO_OF_DAYS_AS_INPUTS = 5;
  public static final int NO_OF_PARALLEL_FETCH = 3;
  public static final int NO_OF_TICKER_TO_TEST = 10;
  public static final int NO_OF_TICKER_TO_TRAIN = 5;
  public static final int NO_TICKER_FOR_CORR = 0;
  public static final int PRIORITY_ACCURACY = 15;
  public static final int PRIORITY_ANN = 20;
  public static final int PRIORITY_CHART = 10;
  public static final int PRIORITY_DATA_LOAD = 20;
  public static final int PRIORITY_FETCH = 7;
  public static final int PRIORITY_OVERALL = 15;
  public static final int PRIORITY_PORTFOLIO = 15;
  public static final int PRIORITY_PREDICTION = 15;
  public static final int STOCK_LIST_FETCH_DURATION = 3;
  public static final boolean USE_EXISTING_PREDICTION_DATA = true;
}
