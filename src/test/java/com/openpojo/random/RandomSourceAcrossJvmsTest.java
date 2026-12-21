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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.endsWith;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

public class RandomSourceAcrossJvmsTest {
  private static final int PROBE_TIMEOUT_MINUTES = 2;
  private static final String SUPPLIED_42 = "Random values come from seed 42 (supplied); run with "
      + "-Dopenpojo.random.seed=42 to generate the same values again.";
  private static final Pattern SEED_LINE = Pattern.compile("Random values come from seed (-?\\d+) \\((\\w+)\\); "
      + "run with -Dopenpojo\\.random\\.seed=(-?\\d+) to generate the same values again\\.$");

  private static String seedLine(long seed, String origin) {
    return "Random values come from seed " + seed + " (" + origin + "); run with -Dopenpojo.random.seed=" + seed
        + " to generate the same values again.";
  }

  @Test
  public void twoJvmsWithTheSameSeedGenerateTheSameValues() throws Exception {
    Run first = probe("-Dopenpojo.random.seed=42");
    Run second = probe("-Dopenpojo.random.seed=42");

    Assert.assertEquals(first.output, 0, first.exitValue);
    Assert.assertFalse(first.output, first.values.isEmpty());
    Assert.assertEquals(first.values, second.values);
    assertThat(first.seedLine(), endsWith(SUPPLIED_42));
  }

  @Test
  public void aGeneratedSeedIsLoggedAndRepeatsTheRun() throws Exception {
    Run unseeded = probe();
    long seed = unseeded.loggedSeed("generated");
    assertThat(unseeded.seedLine(), endsWith(seedLine(seed, "generated")));

    Run rerun = probe("-Dopenpojo.random.seed=" + seed);

    Assert.assertEquals(unseeded.values, rerun.values);
    assertThat(rerun.seedLine(), endsWith(seedLine(seed, "supplied")));
  }

  @Test
  public void theSeedIsPrintedUnderTheDefaultJavaLoggingSetup() throws Exception {
    Run supplied = probeWith(RandomValuesProbe.JAVA_LOGGING, "-Dopenpojo.random.seed=42");

    Assert.assertEquals("OpenPojo: " + SUPPLIED_42, supplied.seedLine());
  }

  @Test
  public void aGeneratedSeedIsPrintedUnderTheDefaultJavaLoggingSetupAndRepeatsTheRun() throws Exception {
    Run unseeded = probeWith(RandomValuesProbe.JAVA_LOGGING);
    long seed = unseeded.loggedSeed("generated");
    Assert.assertEquals("OpenPojo: " + seedLine(seed, "generated"), unseeded.seedLine());

    Run rerun = probeWith(RandomValuesProbe.JAVA_LOGGING, "-Dopenpojo.random.seed=" + seed);

    Assert.assertEquals(unseeded.values, rerun.values);
  }

  @Test
  public void anotherSeedGeneratesOtherValues() throws Exception {
    Run first = probe("-Dopenpojo.random.seed=42");
    Run second = probe("-Dopenpojo.random.seed=43");

    Assert.assertEquals(first.values.size(), second.values.size());
    Assert.assertNotEquals(first.values, second.values);
  }

  @Test
  public void withoutASeedEachJvmGeneratesOtherValues() throws Exception {
    Assert.assertNotEquals(probe().values, probe().values);
  }

  @Test
  public void anInvalidSeedStopsTheRunNamingTheValue() throws Exception {
    Run run = probe("-Dopenpojo.random.seed=forty-two");

    Assert.assertNotEquals(run.output, 0, run.exitValue);
    assertThat(run.output, containsString("-Dopenpojo.random.seed=[forty-two]"));
    assertThat(run.output, not(containsString(RandomValuesProbe.VALUE_LINE)));
  }

  private static Run probe(String... properties) throws IOException, InterruptedException {
    return probeWith(null, properties);
  }

  private static Run probeWith(String argument, String... properties) throws IOException, InterruptedException {
    List<String> command = new ArrayList<String>();
    command.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getPath());
    for (String property : properties)
      command.add(property);
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add(RandomValuesProbe.class.getName());
    if (argument != null)
      command.add(argument);

    File log = Files.createTempFile("random-values-probe", ".log").toFile();
    log.deleteOnExit();
    Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log).start();
    if (!process.waitFor(PROBE_TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
      process.destroyForcibly();
      Assert.fail("The probe did not finish in " + PROBE_TIMEOUT_MINUTES + " minutes:\n" + read(log));
    }

    Run run = new Run();
    run.exitValue = process.exitValue();
    run.output = read(log);
    for (String line : run.output.split("\\r?\\n")) {
      if (line.startsWith(RandomValuesProbe.VALUE_LINE))
        run.values.add(line);
      if (line.contains("Random values come from seed"))
        run.seedLines.add(line);
    }
    return run;
  }

  private static String read(File log) throws IOException {
    return new String(Files.readAllBytes(log.toPath()), "UTF-8");
  }

  private static class Run {
    private final List<String> values = new ArrayList<String>();
    private final List<String> seedLines = new ArrayList<String>();
    private String output;
    private int exitValue;

    private String seedLine() {
      Assert.assertEquals("Expected the seed line once in:\n" + output, 1, seedLines.size());
      return seedLines.get(0);
    }

    private long loggedSeed(String origin) {
      Matcher matcher = SEED_LINE.matcher(seedLine());
      Assert.assertTrue("Not a seed line: " + seedLine(), matcher.find());
      Assert.assertEquals(origin, matcher.group(2));
      Assert.assertEquals(matcher.group(1), matcher.group(3));
      return Long.parseLong(matcher.group(1));
    }
  }
}
