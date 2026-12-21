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

package com.openpojo.business.internal.cache;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class BusinessKeyFieldCacheTest {
  private BusinessKeyFieldCache cache;

  @Before
  public void setup() {
    cache = new BusinessKeyFieldCache();
  }

  @Test
  public void whenCacheEmptyNullIsReturned() {
    Assert.assertNull(cache.get("SomePojo"));
  }

  @Test
  public void whenEntryAddedCanBeReturned() {
    List<BusinessKeyField> someList = new ArrayList<BusinessKeyField>();

    String anyCacheEntry = "SomeClass";
    cache.add(anyCacheEntry, someList);

    Affirm.affirmTrue("Should keep the same instance", someList == cache.get(anyCacheEntry));
  }

  @Test
  public void threadsUsingItAtOnceTakeTurnsOnItsMap() throws InterruptedException {
    OverlapRecordingMap<List<BusinessKeyField>> map = new OverlapRecordingMap<List<BusinessKeyField>>();
    final BusinessKeyFieldCache shared = new BusinessKeyFieldCache(map);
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
              shared.add(thread + i, Collections.<BusinessKeyField>emptyList());
              shared.get(thread + i);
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
      Assert.assertFalse("A thread was still using the cache after 30 seconds", thread.isAlive());
    }

    Assert.assertNull("A thread failed while using the cache", failure.get());
    Assert.assertFalse("Two threads were inside the cache's map at once", map.overlapped());
  }
}
