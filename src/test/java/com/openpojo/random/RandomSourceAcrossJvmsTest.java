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

import org.junit.Assert;
import org.junit.Test;

public class RandomSourceAcrossJvmsTest {
  private static final int PROBE_TIMEOUT_MINUTES = 2;

  @Test
  public void twoJvmsWithTheSameSeedGenerateTheSameValues() throws Exception {
    Run first = probe("42");
    Run second = probe("42");

    Assert.assertEquals(first.output, 0, first.exitValue);
    Assert.assertFalse(first.output, first.values.isEmpty());
    Assert.assertEquals(first.values, second.values);
    Assert.assertEquals(first.output, Long.valueOf(42), first.seed);
  }

  @Test
  public void theSeedAValidatorMadeRepeatsItsRunInAnotherJvm() throws Exception {
    Run unseeded = probe();
    Assert.assertNotNull(unseeded.output, unseeded.seed);

    Run rerun = probe(String.valueOf(unseeded.seed));

    Assert.assertFalse(unseeded.output, unseeded.values.isEmpty());
    Assert.assertEquals(unseeded.values, rerun.values);
  }

  @Test
  public void anotherSeedGeneratesOtherValues() throws Exception {
    Run first = probe("42");
    Run second = probe("43");

    Assert.assertEquals(first.values.size(), second.values.size());
    Assert.assertNotEquals(first.values, second.values);
  }

  @Test
  public void withoutASeedEachJvmGeneratesOtherValues() throws Exception {
    Run first = probe();
    Run second = probe();

    Assert.assertNotEquals(first.seed, second.seed);
    Assert.assertNotEquals(first.values, second.values);
  }

  private static Run probe(String... arguments) throws IOException, InterruptedException {
    List<String> command = new ArrayList<String>();
    command.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getPath());
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add(RandomValuesProbe.class.getName());
    for (String argument : arguments)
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
      if (line.startsWith(RandomValuesProbe.SEED_LINE))
        run.seed = Long.parseLong(line.substring(RandomValuesProbe.SEED_LINE.length()));
    }
    return run;
  }

  private static String read(File log) throws IOException {
    return new String(Files.readAllBytes(log.toPath()), "UTF-8");
  }

  private static class Run {
    private final List<String> values = new ArrayList<String>();
    private Long seed;
    private String output;
    private int exitValue;
  }
}
