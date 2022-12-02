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

package com.lostsaloon.stock.provider.impl;

import java.util.List;

public class FinnHubStockCandle {

  private List<Double> c;
  private List<Double> h;
  private List<Double> l;
  private List<Double> o;
  private String s;
  private List<Long> t;
  private List<Long> v;

  public List<Double> getC() {
    return c;
  }

  public void setC(List<Double> c) {
    this.c = c;
  }

  public List<Double> getH() {
    return h;
  }

  public void setH(List<Double> h) {
    this.h = h;
  }

  public List<Double> getL() {
    return l;
  }

  public void setL(List<Double> l) {
    this.l = l;
  }

  public List<Double> getO() {
    return o;
  }

  public void setO(List<Double> o) {
    this.o = o;
  }

  public String getS() {
    return s;
  }

  public void setS(String s) {
    this.s = s;
  }

  public List<Long> getT() {
    return t;
  }

  public void setT(List<Long> t) {
    this.t = t;
  }

  public List<Long> getV() {
    return v;
  }

  public void setV(List<Long> v) {
    this.v = v;
  }

  @Override
  public String toString() {
    return "FinnHubStockCandle{" + "c=" + c + ", h=" + h + ", l=" + l + ", o=" + o + ", s='" + s + '\'' + ", t=" + t + ", v=" + v
        + '}';
  }
}
