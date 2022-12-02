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

package com.lostsaloon.stock.data;

import com.dydabo.blackbox.BlackBoxable;
import com.lostsaloon.stock.jobs.AbstractJob.Action;
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class JobUpdateStatus implements BlackBoxable {

  private Instant lastUpdate;
  private String symbol;
  private Action action;
  private Method method;

  public JobUpdateStatus(String symbol, Action action, Method method) {
    this.symbol = symbol;
    this.action = action;
    this.method = method;
  }

  public JobUpdateStatus(String symbol, Action action, Method method, Instant lastUpdate) {
    this.lastUpdate = lastUpdate;
    this.symbol = symbol;
    this.action = action;
    this.method = method;
  }

  public JobUpdateStatus() {

  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.ofNullable(getSymbol()), Optional.ofNullable(getAction()), Optional.ofNullable(getMethod()));
  }

  public String getSymbol() {
    return symbol;
  }

  public Action getAction() {
    return action;
  }

  public void setAction(Action action) {
    this.action = action;
  }

  public Method getMethod() {
    return method;
  }

  public void setMethod(Method method) {
    this.method = method;
  }

  public void setSymbol(String symbol) {
    this.symbol = symbol;
  }

  public Instant getLastUpdate() {
    return lastUpdate;
  }

  public void setLastUpdate(Instant lastUpdate) {
    this.lastUpdate = lastUpdate;
  }

  public String toString() {
    return "DataFetchUpdate{" + "lastUpdate=" + lastUpdate + ", symbol='" + symbol + '\'' + '}';
  }
}
