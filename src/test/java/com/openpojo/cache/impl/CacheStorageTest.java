/*
 * Copyright (c) 2010-2018 Osman Shoukry
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied.
 *
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.openpojo.cache.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import com.openpojo.cache.CacheStorage;
import org.junit.Before;
import org.junit.Test;
import org.testng.Assert;

/**
 * @author oshoukry
 */
public abstract class CacheStorageTest {
  private CacheStorage<String> cache;

  @Before
  public void setup() {
    cache = getCacheStorage();
  }

  @Test
  public void canAddAndGetItem() {
    String key = "key";
    Assert.assertNull(cache.get(key));
    String value = "value";

    cache.add(key, value);
    Assert.assertEquals(value, cache.get(key));
  }

  @Test
  public void canClear() {
    String key = "key";
    String value = "value";
    cache.add(key, value);
    Assert.assertEquals(value, cache.get(key));
    cache.clear();
    Assert.assertNull(cache.get(key));
  }

  @Test
  public void threadsUsingItAtOnceTakeTurnsOnItsMap() throws InterruptedException {
    OverlapRecordingMap map = new OverlapRecordingMap();
    final CacheStorage<String> shared = getCacheStorage(map);
    final CountDownLatch start = new CountDownLatch(1);
    final AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
    List<Thread> threads = new ArrayList<Thread>();
    for (int t = 0; t < 8; t++) {
      final String thread = "thread" + t;
      threads.add(new Thread(new Runnable() {
        public void run() {
          try {
            if (!start.await(10, TimeUnit.SECONDS))
              throw new IllegalStateException("The threads were never started together");
            for (int i = 0; i < 50; i++) {
              shared.add(thread + i, "value");
              shared.get(thread + i);
              if (i % 10 == 0)
                shared.clear();
            }
          } catch (Throwable thrown) {
            failure.compareAndSet(null, thrown);
          }
        }
      }));
    }
    for (Thread thread : threads)
      thread.start();
    start.countDown();
    for (Thread thread : threads) {
      thread.join(30000);
      Assert.assertFalse(thread.isAlive(), "A thread was still using the cache after 30 seconds");
    }

    Assert.assertNull(failure.get(), "A thread failed while using the cache");
    Assert.assertFalse(map.overlapped(), "Two threads were inside the cache's map at once");
  }

  public abstract CacheStorage<String> getCacheStorage();

  public abstract CacheStorage<String> getCacheStorage(Map<String, String> map);
}
