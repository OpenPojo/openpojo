/*
 * Copyright (c) 2010-2026 Osman Shoukry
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

package com.openpojo.random;

import java.lang.ref.WeakReference;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.registry.internal.ScopedConfiguration;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

public class RandomSourceTest {
  private static final int THREADS = 8;
  private static final int GC_ATTEMPTS = 50;

  @Test
  public void aThreadKeepsItsSeed() {
    Assert.assertEquals(RandomSource.getSeed(), RandomSource.getSeed());
  }

  @Test
  public void reseedingWithTheSameKeyRepeatsTheValues() {
    RandomSource.reseed("a key");
    long[] first = draw(5);
    RandomSource.reseed("a key");

    Assert.assertArrayEquals(first, draw(5));
  }

  @Test
  public void reseedingForAClassUsesItsNameAsTheKey() {
    RandomSource.reseed(RandomSourceTest.class.getName());
    long[] byName = draw(5);
    RandomSource.reseed(RandomSourceTest.class);

    Assert.assertArrayEquals(byName, draw(5));
  }

  @Test
  public void reseedingWithAnotherKeyGivesOtherValues() {
    RandomSource.reseed("a key");
    long[] first = draw(5);
    RandomSource.reseed("another key");

    Assert.assertFalse(Arrays.equals(first, draw(5)));
  }

  @Test
  public void reseedingOneThreadLeavesAnotherThreadsValuesAlone() throws InterruptedException {
    RandomSource.reseed("a key");
    long[] expected = draw(5);

    RandomSource.reseed("a key");
    long[] firstHalf = draw(2);
    final AtomicReference<Random> otherThreads = new AtomicReference<Random>();
    Thread other = new Thread(new Runnable() {
      public void run() {
        RandomSource.reseed("another key");
        RandomSource.getRandom().nextLong();
        otherThreads.set(RandomSource.getRandom());
      }
    });
    other.start();
    other.join();
    long[] secondHalf = draw(3);

    Assert.assertNotSame(RandomSource.getRandom(), otherThreads.get());
    Assert.assertArrayEquals(expected, new long[] { firstHalf[0], firstHalf[1], secondHalf[0], secondHalf[1],
        secondHalf[2] });
  }

  @Test
  public void threadsWithTheSameNameDrawDifferentValues() throws Exception {
    Set<Long> drawn = Collections.synchronizedSet(new HashSet<Long>());
    List<Thread> threads = new ArrayList<Thread>();
    for (int i = 0; i < THREADS; i++)
      threads.add(new Thread(firstValueInto(drawn), "worker"));

    runAll(threads);

    Assert.assertEquals(THREADS, drawn.size());
  }

  @Test
  public void unnamedVirtualThreadsDrawDifferentValues() throws Exception {
    Assume.assumeTrue("Virtual threads need Java 21", JavaRuntime.featureVersion() >= 21);
    Set<Long> drawn = Collections.synchronizedSet(new HashSet<Long>());
    List<Thread> threads = new ArrayList<Thread>();
    for (int i = 0; i < THREADS; i++)
      threads.add(unstartedVirtualThread(firstValueInto(drawn)));

    runAll(threads);

    Assert.assertEquals(THREADS, drawn.size());
  }

  @Test
  public void eachThreadHasASeedOfItsOwn() throws Exception {
    final Set<Long> seeds = Collections.synchronizedSet(new HashSet<Long>());
    seeds.add(RandomSource.getSeed());
    List<Thread> threads = new ArrayList<Thread>();
    for (int i = 0; i < THREADS; i++)
      threads.add(new Thread(new Runnable() {
        public void run() {
          seeds.add(RandomSource.getSeed());
        }
      }, "worker"));

    runAll(threads);

    Assert.assertEquals(THREADS + 1, seeds.size());
  }

  @Test
  public void aThreadsSourceDoesNotKeepOpenPojosClassLoaderAlive() throws Exception {
    assertCollected(drawOnThisThreadWithAnotherCopyOfOpenPojo(false));
  }

  @Test
  public void aValidatorsSourceDoesNotKeepOpenPojosClassLoaderAlive() throws Exception {
    assertCollected(drawOnThisThreadWithAnotherCopyOfOpenPojo(true));
  }

  private static void assertCollected(WeakReference<ClassLoader> openPojoLoader) throws InterruptedException {
    for (int i = 0; i < GC_ATTEMPTS && openPojoLoader.get() != null; i++) {
      System.gc();
      Thread.sleep(10);
    }
    Assert.assertNull("OpenPojo's class loader is still reachable", openPojoLoader.get());
  }

  /**
   * A second OpenPojo, as an application server or a test runner that reloads it holds, draws on this thread, which
   * outlives it, and is then let go.
   *
   * @param inAValidator
   *     true to draw as a validator does, under a configuration with a seed, and false to draw outside one.
   */
  private static WeakReference<ClassLoader> drawOnThisThreadWithAnotherCopyOfOpenPojo(boolean inAValidator)
      throws Exception {
    URLClassLoader loader = new URLClassLoader(
        new URL[] { RandomSource.class.getProtectionDomain().getCodeSource().getLocation() },
        ClassLoader.getSystemClassLoader().getParent());
    Class<?> source = loader.loadClass(RandomSource.class.getName());
    Assert.assertNotSame(RandomSource.class, source);
    if (inAValidator) {
      Class<?> configuration = loader.loadClass(ScopedConfiguration.class.getName());
      Object seeded = configuration.getConstructor(Collection.class, Collection.class, long.class)
          .newInstance(Collections.emptyList(), Collections.emptyList(), 42L);
      Object previous = configuration.getMethod("enter").invoke(seeded);
      try {
        Assert.assertEquals(42L, source.getMethod("getSeed").invoke(null));
        source.getMethod("getRandom").invoke(null);
      } finally {
        configuration.getMethod("leave", configuration).invoke(null, previous);
      }
    } else {
      source.getMethod("getRandom").invoke(null);
      source.getMethod("getSeed").invoke(null);
    }
    loader.close();
    return new WeakReference<ClassLoader>(loader);
  }

  private static Runnable firstValueInto(final Set<Long> drawn) {
    return new Runnable() {
      public void run() {
        drawn.add(RandomSource.getRandom().nextLong());
      }
    };
  }

  private static void runAll(List<Thread> threads) throws InterruptedException {
    for (Thread thread : threads)
      thread.start();
    for (Thread thread : threads)
      thread.join();
  }

  /**
   * {@code Thread.ofVirtual().unstarted(task)}, called by reflection because this file compiles for Java 8.
   */
  private static Thread unstartedVirtualThread(Runnable task) throws Exception {
    Object builder = Thread.class.getMethod("ofVirtual").invoke(null);
    return (Thread) Class.forName("java.lang.Thread$Builder").getMethod("unstarted", Runnable.class)
        .invoke(builder, task);
  }

  private static long[] draw(int count) {
    long[] values = new long[count];
    for (int i = 0; i < count; i++)
      values[i] = RandomSource.getRandom().nextLong();
    return values;
  }
}
