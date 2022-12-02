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

package com.lostsaloon.stock.servlets;

import com.lostsaloon.stock.jobs.Job;
import com.lostsaloon.stock.jobs.db.DatabaseCleanup;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class JobScheduler {
  private final Logger logger = LogManager.getLogger();
  private final ScheduledExecutorService scheduledPool;
  private final LinkedBlockingQueue<Job> priorityQueue;
  private final ExecutorService singleThreadExecutor;
  private final ExecutorService cachedPool;
  private int jobsSkipped;
  private int jobScheduled;

  public JobScheduler() {
    singleThreadExecutor = Executors.newSingleThreadExecutor();
    scheduledPool = Executors.newScheduledThreadPool(3);
    cachedPool = Executors.newFixedThreadPool(8);
    priorityQueue = new LinkedBlockingQueue<>();
    scheduledPool.scheduleWithFixedDelay(new DatabaseCleanup(), 60, 240, TimeUnit.MINUTES);
    scheduledPool.scheduleWithFixedDelay(scheduleNextJobs(), 5, 1, TimeUnit.SECONDS);
    scheduledPool.scheduleWithFixedDelay(printStats(), 10, 30, TimeUnit.SECONDS);
  }

  private Runnable scheduleNextJobs() {
    return () -> {
      double totalPriority = 0.0;
      while (totalPriority < .9950) {
        Job job = priorityQueue.poll();
        if (job == null) {
          return;
        }
        logger.info("Scheduling {} [{}]", job.getName(), job.getJobPriority());
        cachedPool.submit(job);
        jobScheduled++;
        totalPriority += (1.0 / job.getJobPriority());
      }
    };
  }

  private Runnable printStats() {
    return () -> {
      logger.info("jobs in queue : {} jobs skipped: {} jobs run: {}", priorityQueue.size(), jobsSkipped, jobScheduled);
      logger.debug("jobs in queue : {}", priorityQueue.stream()
                                                      .map(Job::getName)
                                                      .collect(Collectors.toList()));
    };
  }

  public <T> CompletableFuture<String> addJob(Job job) {
    CompletableFuture<String> completableFuture = new CompletableFuture<>();
    if (job == null) {
      completableFuture.complete(null);
    } else if (priorityQueue.contains(job)) {
      logger.debug("Skipping {} as it is already in queue", job.getName());
      jobsSkipped++;
      completableFuture.complete(null);
    } else {
      job.setCompletableFuture(completableFuture);
      priorityQueue.add(job);
    }
    return completableFuture;
  }

  public void jobFinished() {
  }

  public ScheduledFuture<?> scheduleJob(Runnable runnable, long delay, TimeUnit unit) {
    return scheduledPool.schedule(runnable, delay, unit);
  }

  public CompletableFuture<String> scheduleJob(Job job, long delay, TimeUnit unit) {
    CompletableFuture<String> completableFuture = new CompletableFuture<>();
    if (job != null) {
      job.setCompletableFuture(completableFuture);
      logger.debug("scheduling {} with delay {} {}", job.getName(), delay, unit.toString()
                                                                               .toLowerCase());
      scheduledPool.schedule(job, delay, unit);
    }
    return completableFuture;
  }

  public void shutdownNow() {
    singleThreadExecutor.shutdownNow();
    scheduledPool.shutdownNow();
  }
}
