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

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

import com.openpojo.log.Logger;
import com.openpojo.random.exception.RandomGeneratorException;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

public class RandomSourceTest {
  private final ByteArrayOutputStream printed = new ByteArrayOutputStream();
  private final PrintStream console = new PrintStream(printed, true);

  @Test
  public void aSuppliedSeedIsUsedAndLoggedAsTheFlagThatRepeatsIt() {
    RecordingLogger logger = new RecordingLogger();

    Assert.assertEquals(42L, RandomSource.readSeed("42", logger, console));

    Assert.assertEquals(Arrays.asList("Random values come from seed 42 (supplied); run with -Dopenpojo.random.seed=42 to "
        + "generate the same values again."), logger.infos);
  }

  @Test
  public void aGeneratedSeedIsLoggedAsTheFlagThatRepeatsIt() {
    RecordingLogger logger = new RecordingLogger();

    long seed = RandomSource.readSeed(null, logger, console);

    Assert.assertEquals(Arrays.asList("Random values come from seed " + seed + " (generated); run with "
        + "-Dopenpojo.random.seed=" + seed + " to generate the same values again."), logger.infos);
  }

  @Test
  public void aLargeSeedIsLoggedWithoutGroupingSeparators() {
    RecordingLogger logger = new RecordingLogger();

    RandomSource.readSeed("-9223372036854775808", logger, console);

    Assert.assertEquals(Arrays.asList("Random values come from seed -9223372036854775808 (supplied); run with "
        + "-Dopenpojo.random.seed=-9223372036854775808 to generate the same values again."), logger.infos);
  }

  @Test
  public void whenTheLoggerShowsInfoTheSeedIsLoggedAndNotPrinted() {
    RandomSource.readSeed("42", new RecordingLogger(), console);

    Assert.assertEquals("", printed.toString());
  }

  @Test
  public void whenTheLoggerHidesInfoTheSeedIsPrintedInstead() {
    RecordingLogger logger = new RecordingLogger();
    logger.infoEnabled = false;

    RandomSource.readSeed("42", logger, console);

    Assert.assertEquals(0, logger.infos.size());
    Assert.assertEquals("OpenPojo: Random values come from seed 42 (supplied); run with -Dopenpojo.random.seed=42 to "
        + "generate the same values again." + System.getProperty("line.separator"), printed.toString());
  }

  @Test
  public void whenTheLoggerHidesInfoAGeneratedSeedIsPrinted() {
    RecordingLogger logger = new RecordingLogger();
    logger.infoEnabled = false;

    long seed = RandomSource.readSeed(null, logger, console);

    Assert.assertEquals("OpenPojo: Random values come from seed " + seed + " (generated); run with "
        + "-Dopenpojo.random.seed=" + seed + " to generate the same values again."
        + System.getProperty("line.separator"), printed.toString());
  }

  @Test
  public void spacesAroundASuppliedSeedAreIgnored() {
    Assert.assertEquals(-7L, RandomSource.readSeed(" -7 ", new RecordingLogger(), console));
  }

  @Test
  public void aSeedThatIsNotAWholeNumberFailsNamingTheValue() {
    assertInvalid("abc");
    assertInvalid("1.5");
    assertInvalid("9223372036854775808");
  }

  @Test
  public void anEmptySeedFails() {
    assertInvalid("");
    assertInvalid("  ");
  }

  @Test
  public void theSeedStaysTheSameForTheLifeOfTheJvm() {
    Assert.assertEquals(RandomSource.getSeed(), RandomSource.getSeed());
  }

  @Test
  public void theRerunFlagNamesTheSeed() {
    Assert.assertEquals("-Dopenpojo.random.seed=" + RandomSource.getSeed(), RandomSource.getRerunFlag());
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

  private static long[] draw(int count) {
    long[] values = new long[count];
    for (int i = 0; i < count; i++)
      values[i] = RandomSource.getRandom().nextLong();
    return values;
  }

  private static void assertInvalid(String seed) {
    try {
      RandomSource.readSeed(seed, new RecordingLogger(), new PrintStream(new ByteArrayOutputStream()));
      Assert.fail("Expected [" + seed + "] to be refused");
    } catch (RandomGeneratorException expected) {
      assertThat(expected.getMessage(), containsString("-Dopenpojo.random.seed=[" + seed + "]"));
      assertThat(expected.getMessage(), containsString("whole number"));
    }
  }

  private static class RecordingLogger extends Logger {
    private final List<String> infos = new ArrayList<String>();
    private boolean infoEnabled = true;

    public boolean isTraceEnabled() { return true; }
    public boolean isDebugEnabled() { return true; }
    public boolean isInfoEnabled() { return infoEnabled; }
    public boolean isWarnEnabled() { return true; }
    public boolean isErrorEnabled() { return true; }
    public boolean isFatalEnabled() { return true; }
    public void trace(Object message) { }
    public void debug(Object message) { }
    public void info(Object message) { infos.add(String.valueOf(message)); }
    public void warn(Object message) { }
    public void error(Object message) { }
    public void fatal(Object message) { }
  }
}
