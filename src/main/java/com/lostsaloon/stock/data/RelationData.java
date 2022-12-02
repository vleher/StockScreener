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

package com.lostsaloon.stock.data;

import com.dydabo.blackbox.BlackBoxable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.tuple.ImmutablePair;

public class RelationData implements BlackBoxable {
  private String ticker;
  private List<ImmutablePair<String, Double>> related = new ArrayList<>();

  public RelationData(String ticker) {
    this.ticker = ticker;
  }

  public void addRelated(ImmutablePair<String, Double> relatedTicker) {
    getRelated().add(relatedTicker);
    Collections.sort(getRelated(), Comparator.comparing(ImmutablePair::getRight, Comparator.reverseOrder()));
    final int s = getRelated().size();
    if (s > 10) {
      getRelated().subList(10, s)
                  .clear();
    }
  }

  public List<ImmutablePair<String, Double>> getRelated() {
    return related;
  }

  public void setRelated(List<ImmutablePair<String, Double>> related) {
    this.related = related;
  }

  @Override
  public List<Optional<Object>> getBBRowKeys() {
    return Arrays.asList(Optional.of(ticker));
  }

  public String getTicker() {
    return ticker;
  }

  public void setTicker(String ticker) {
    this.ticker = ticker;
  }
}
