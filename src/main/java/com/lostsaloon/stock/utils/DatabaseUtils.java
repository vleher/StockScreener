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

package com.lostsaloon.stock.utils;

import com.dydabo.blackbox.BlackBox;
import com.dydabo.blackbox.BlackBoxException;
import com.dydabo.blackbox.BlackBoxable;
import com.dydabo.blackbox.cassandra.CassandraBlackBox;
import com.dydabo.blackbox.cassandra.db.CassandraConnectionManager;
import com.dydabo.blackbox.hbase.HBaseBlackBox;
import com.dydabo.blackbox.hbase.db.HBaseConnectionManager;
import com.dydabo.blackbox.mongodb.MongoBlackBox;
import com.dydabo.blackbox.mongodb.db.MongoDBConnectionManager;
import com.dydabo.blackbox.redis.RedisBlackBox;
import com.dydabo.blackbox.redis.db.RedisConnectionManager;
import com.lostsaloon.stock.data.DailyTicker;
import com.lostsaloon.stock.data.JobUpdateStatus;
import com.lostsaloon.stock.data.TickerData;
import com.lostsaloon.stock.db.exception.StockApplicationException;
import com.lostsaloon.stock.jobs.AbstractJob.Action;
import com.lostsaloon.stock.jobs.AbstractJob.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.apache.commons.configuration2.XMLConfiguration;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.hbase.HBaseConfiguration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DatabaseUtils {
  static final Database defaultDatabase = Database.REDIS;
  private static final Object lockObject = new Object();
  private static final Logger logger = LogManager.getLogger();
  private static final Map<String, DailyTicker> tickerData = new ConcurrentHashMap<>();
  private static final List<String> tickerList = new ArrayList<>();
  private static Set<Pair<String, String>> pairs = Collections.emptySet();

  public static Set<Pair<String, String>> getLeftInPair(String ticker) {
    return getPairs().stream()
                     .filter(pair -> pair.getLeft()
                                         .equals(ticker))
                     .collect(Collectors.toSet());
  }

  public static Set<Pair<String, String>> getPairs() {
    if (pairs == null || pairs.isEmpty()) {
      synchronized (lockObject) {
        if (pairs == null || pairs.isEmpty()) {
          pairs = new HashSet<>();
          final List<String> currentList = getTickerList();
          currentList.forEach(s -> currentList.forEach(t -> pairs.add(new ImmutablePair<>(s, t))));
        }
      }
    }
    return new HashSet(pairs);
  }

  public static List<String> getTickerList() {
    return getTickerList(false);
  }

  public static List<String> getTickerList(boolean clear) {
    if (clear) {
      synchronized (lockObject) {
        tickerList.clear();
      }
    }

    if (tickerList.isEmpty()) {
      synchronized (lockObject) {
        if (tickerList.isEmpty()) {
          try {
            List<TickerData> listOfStocks = DatabaseUtils.<TickerData>getDatabaseBlackBox()
                                                         .search(new TickerData());
            Set<String> tickerSet = listOfStocks.stream()
                                                .map(TickerData::getSymbol)
                                                .filter(
                                                    s -> !(s.contains("=") || s.contains("-") || s.contains(".") || s.contains("+")
                                                        || (s.contains("^"))))
                                                .collect(Collectors.toSet());
            final List<JobUpdateStatus> queryList = tickerSet.stream()
                                                             .map(s -> new JobUpdateStatus(s, Action.FETCH, Method.ALL))
                                                             .collect(Collectors.toList());
            List<JobUpdateStatus> statusList = DatabaseUtils.<JobUpdateStatus>getDatabaseBlackBox()
                                                            .fetch(queryList);
            final List<String> fetchedTickerList = statusList.stream()
                                                             .sorted(Comparator.comparing(JobUpdateStatus::getLastUpdate))
                                                             .peek(jobUpdateStatus -> tickerSet.remove(jobUpdateStatus.getSymbol()))
                                                             .map(JobUpdateStatus::getSymbol)
                                                             .collect(Collectors.toList());
            //            tickerList.addAll(
            //                Arrays.asList("SCKT", "LODE", "CAN", "NCTY", "UAMY", "EBON", "ZKIN", "CAPA", "CLPS", "LKCO", "MYT",
            //               "MFH", "AEI",
            //                              "TIRX", "SOS", "VIOT", "EOLS", "WATT", "ANTE", "CCIV"));
            tickerList.addAll(tickerSet);
            tickerList.addAll(fetchedTickerList);
            logger.info("Fetched ticker list : {}", tickerList.size());
          } catch (BlackBoxException | StockApplicationException | ConfigurationException e) {
            logger.catching(e);
          }
        }
      }
    }
    return tickerList;
  }

  public static <T extends BlackBoxable> BlackBox<T> getDatabaseBlackBox()
      throws StockApplicationException, ConfigurationException {
    return getDatabaseBlackBox(Utils.getAppConfiguration());
  }

  public static <T extends BlackBoxable> BlackBox<T> getDatabaseBlackBox(XMLConfiguration configuration)
      throws StockApplicationException {
    return getDatabaseBlackBox(configuration, defaultDatabase);
  }

  public static <T extends BlackBoxable> BlackBox<T> getDatabaseBlackBox(XMLConfiguration configuration, Database currentDatabase)
      throws StockApplicationException {
    Objects.requireNonNull(currentDatabase);
    if (currentDatabase.equals(Database.CASSANDRA)) {
      CassandraConnectionManager connectionManager = new CassandraConnectionManager("localhost", 9043);
      return new CassandraBlackBox<>(connectionManager);
    } else {
      if (currentDatabase.equals(Database.HBASE)) {
        HBaseConnectionManager connectionManager = new HBaseConnectionManager(getHBaseConfig(configuration));
        return new HBaseBlackBox<>(connectionManager);
      } else {
        if (currentDatabase.equals(Database.REDIS)) {
          RedisConnectionManager connectionManager = new RedisConnectionManager(configuration.getString("redis.host"),
                                                                                configuration.getInt("redis.port"),
                                                                                configuration.getInt("redis.database"));
          return new RedisBlackBox<>(connectionManager);
        } else {
          if (currentDatabase.equals(Database.MONGODB)) {
            MongoDBConnectionManager connectionManager = new MongoDBConnectionManager(null, "stockapp", "stockapp");
            return new MongoBlackBox<>(connectionManager);
          }
        }
      }
    }
    throw new StockApplicationException("No Database configured");
  }

  private static Configuration getHBaseConfig(XMLConfiguration configuration) {
    Configuration hBaseConfig = HBaseConfiguration.create();
    hBaseConfig.set("hbase.zookeeper.quorum", configuration.getString("hbase.zookeeper.quorum"));
    hBaseConfig.set("hbase.zookeeper.property.clientPort", configuration.getString("hbase.zookeeper.property" + ".clientPort"));
    return hBaseConfig;
  }

  public static Set<Pair<String, String>> getRightInPair(String ticker) {
    final List<String> currentList = getTickerList();
    final HashSet<Pair<String, String>> rightInPair = new HashSet<>();
    currentList.forEach(s -> currentList.forEach(t -> {
      if (ticker.equals(t)) {
        rightInPair.add(new ImmutablePair<>(s, t));
      }
    }));

    return rightInPair;
  }

  public static Map<String, DailyTicker> getTickerData() {
    return tickerData;
  }

  public enum Database {
    HBASE, CASSANDRA, MONGODB, REDIS
  }
}
