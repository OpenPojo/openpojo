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

import java.io.PrintStream;
import java.util.Random;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.exception.RandomGeneratorException;
import com.openpojo.registry.internal.ScopedConfiguration;

/**
 * The source every random value OpenPojo generates is drawn from, so one seed repeats them all.
 * <br>
 * The seed is read once per JVM from the system property {@value #SEED_PROPERTY}, or generated when it is not set, and
 * logged at INFO as the flag that repeats it; when the active logger does not show INFO, the line is printed to
 * standard error instead, so it is seen on every logging setup. Each thread draws from its own {@link Random}; the
 * validator restarts the current thread's before each tester, at a point derived from the seed and the name of the
 * class it tests, so a tester gets the same values on a class whichever tests ran before it. OpenPojo's testers also
 * restart it there when called directly; a tester of your own called directly calls {@link #reseed(Class)} first.
 * <br>
 * A {@link RandomGenerator} you register draws from {@link #getRandom()} to be repeated by the same seed.
 */
public final class RandomSource {
  /**
   * The system property that supplies the seed, a whole number such as the one logged by an earlier run.
   */
  public static final String SEED_PROPERTY = "openpojo.random.seed";

  private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;
  private static final long FIRST_MIX = 0xBF58476D1CE4E5B9L;
  private static final long SECOND_MIX = 0x94D049BB133111EBL;
  private static final int CHARACTER_MULTIPLIER = 31;

  private static volatile Long seed;

  private static final ThreadLocal<Random> RANDOM = new ThreadLocal<Random>() {
    @Override
    protected Random initialValue() {
      return new Random(mix(getJvmSeed(), Thread.currentThread().getName()));
    }
  };

  private RandomSource() {
    throw new UnsupportedOperationException(RandomSource.class.getName() + " should not be constructed!");
  }

  /**
   * @return the current thread's source, or the source of the validator running on it when it was built with
   * {@code withSeed}; draw from it when you need it rather than keeping it, since each thread has its own.
   */
  public static Random getRandom() {
    ScopedConfiguration scope = ScopedConfiguration.current();
    Random scoped = scope == null ? null : scope.getRandom();
    return scoped != null ? scoped : RANDOM.get();
  }

  /**
   * @return the seed of the validator running on this thread when it was built with {@code withSeed}, otherwise the
   * seed of this JVM, read or generated on first use.
   * @throws RandomGeneratorException
   *     if {@value #SEED_PROPERTY} is set to anything but a whole number.
   */
  public static long getSeed() {
    Long scoped = scopedSeed();
    return scoped != null ? scoped : getJvmSeed();
  }

  /**
   * @return how to repeat the current random values: the flag that repeats this JVM's, such as
   * {@code -Dopenpojo.random.seed=42}, or {@code ValidatorBuilder.withSeed(42)} while a validator built with it runs.
   */
  public static String getRerunFlag() {
    Long scoped = scopedSeed();
    return scoped != null ? "ValidatorBuilder.withSeed(" + scoped + ")" : asFlag(getJvmSeed());
  }

  private static Long scopedSeed() {
    ScopedConfiguration scope = ScopedConfiguration.current();
    return scope == null ? null : scope.getSeed();
  }

  private static long getJvmSeed() {
    Long current = seed;
    if (current == null)
      current = readSeedOnce();
    return current;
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
   * draws the same values whether a validator runs it or it is called directly.
   *
   * @param clazz
   *     The class being tested.
   */
  public static void reseed(Class<?> clazz) {
    reseed(clazz.getName());
  }

  private static synchronized long readSeedOnce() {
    if (seed == null)
      seed = readSeed(System.getProperty(SEED_PROPERTY), LoggerFactory.getLogger(RandomSource.class), System.err);
    return seed;
  }

  static long readSeed(String supplied, Logger logger, PrintStream console) {
    final long value;
    final String origin;
    if (supplied == null) {
      value = new Random().nextLong();
      origin = "generated";
    } else {
      value = parse(supplied);
      origin = "supplied";
    }
    String line = "Random values come from seed " + value + " (" + origin + "); run with " + asFlag(value)
        + " to generate the same values again.";
    if (logger.isInfoEnabled())
      logger.info(line);
    else
      console.println("OpenPojo: " + line);
    return value;
  }

  private static long parse(String supplied) {
    try {
      return Long.parseLong(supplied.trim());
    } catch (NumberFormatException notANumber) {
      throw RandomGeneratorException.getInstance("Invalid -D" + SEED_PROPERTY + "=[" + supplied + "]: the seed must be a "
          + "whole number from " + Long.MIN_VALUE + " to " + Long.MAX_VALUE + ", such as the one OpenPojo logs when it "
          + "generates one.");
    }
  }

  private static String asFlag(long value) {
    return "-D" + SEED_PROPERTY + "=" + value;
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
