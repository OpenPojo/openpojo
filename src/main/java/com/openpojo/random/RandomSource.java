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

import java.util.Random;

import com.openpojo.registry.internal.ScopedConfiguration;

/**
 * The source every random value OpenPojo generates is drawn from, so one seed repeats what a validator draws.
 * <br>
 * Each validator has a seed: the one given to {@code ValidatorBuilder.withSeed}, or one its builder makes. While it
 * runs, the thread running it draws from that seed, and the source is restarted before each tester at a point derived
 * from the seed and the name of the class it tests, so a tester gets the same values on a class on any thread,
 * whichever tests ran before it. A failure names the seed as {@code ValidatorBuilder.withSeed(<seed>L)}; build the
 * validator with it to draw the same values again.
 * <br>
 * Outside a validator each thread draws from a {@link Random} of its own, with a seed of its own, so two threads do not
 * draw the same values. Values you draw there yourself are not repeated by any seed. OpenPojo's testers called
 * directly restart it from that seed and the name of the class, so a validator built with the seed their own failure
 * messages name repeats them; a tester of your own called directly calls {@link #reseed(Class)} first.
 * <br>
 * A {@link RandomGenerator} you register draws from {@link #getRandom()} to be repeated by the same seed.
 */
public final class RandomSource {
  private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;
  private static final long FIRST_MIX = 0xBF58476D1CE4E5B9L;
  private static final long SECOND_MIX = 0x94D049BB133111EBL;
  private static final int CHARACTER_MULTIPLIER = 31;

  private static final ThreadLocal<Long> THREAD_SEED = new ThreadLocal<Long>() {
    @Override
    protected Long initialValue() {
      return new Random().nextLong();
    }
  };

  private static final ThreadLocal<Random> THREAD_RANDOM = new ThreadLocal<Random>() {
    @Override
    protected Random initialValue() {
      return new Random(THREAD_SEED.get());
    }
  };

  private RandomSource() {
    throw new UnsupportedOperationException(RandomSource.class.getName() + " should not be constructed!");
  }

  /**
   * @return the source of the validator running on this thread, otherwise the thread's own; draw from it when you need
   * it rather than keeping it, since each thread has its own.
   */
  public static Random getRandom() {
    ScopedConfiguration scope = ScopedConfiguration.current();
    return scope != null ? scope.getRandom() : THREAD_RANDOM.get();
  }

  /**
   * @return the seed of the validator running on this thread, otherwise the seed of the thread's own source, made when
   * the thread first asks for it.
   */
  public static long getSeed() {
    ScopedConfiguration scope = ScopedConfiguration.current();
    return scope != null ? scope.getSeed() : THREAD_SEED.get();
  }

  /**
   * Restarts the current thread's source at a point derived from the seed and the given key, so the values drawn after
   * it depend only on the two.
   *
   * @param key
   *     What the values are for, such as the name of the class being validated.
   */
  public static void reseed(String key) {
    getRandom().setSeed(mix(getSeed(), key));
  }

  /**
   * Restarts the current thread's source where each tester starts on the given class, keyed by its name, so a tester
   * called directly draws the values it draws in a validator built with the thread's seed.
   *
   * @param clazz
   *     The class being tested.
   */
  public static void reseed(Class<?> clazz) {
    reseed(clazz.getName());
  }

  static long mix(long seed, String key) {
    long mixed = seed;
    for (int i = 0; i < key.length(); i++)
      mixed = mixed * CHARACTER_MULTIPLIER + key.charAt(i);
    mixed += GOLDEN_GAMMA;
    mixed = (mixed ^ (mixed >>> 30)) * FIRST_MIX;
    mixed = (mixed ^ (mixed >>> 27)) * SECOND_MIX;
    return mixed ^ (mixed >>> 31);
  }
}
