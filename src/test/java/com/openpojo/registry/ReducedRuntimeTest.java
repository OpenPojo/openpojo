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

package com.openpojo.registry;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;

import com.openpojo.reflection.internal.runtime.JavaRuntime;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

/**
 * Starts OpenPojo on a JDK with optional modules left out, the way a jlink image would ship it.
 */
public class ReducedRuntimeTest {
  private static final int PROBE_TIMEOUT_MINUTES = 2;

  @Test
  public void startsAndGeneratesWithOnlyTheBaseModules() throws Exception {
    assertProbeSucceedsWith("java.base,java.logging");
  }

  @Test
  public void startsAndGeneratesWithXmlButWithoutSql() throws Exception {
    assertProbeSucceedsWith("java.base,java.logging,java.xml");
  }

  private static void assertProbeSucceedsWith(String modules) throws IOException, InterruptedException {
    Assume.assumeTrue("--limit-modules needs Java 9+", JavaRuntime.featureVersion() >= 9);
    String java = new File(new File(System.getProperty("java.home"), "bin"), "java").getPath();
    File log = Files.createTempFile("reduced-runtime", ".log").toFile();
    log.deleteOnExit();
    Process probe = new ProcessBuilder(java, "--limit-modules", modules,
        "-cp", System.getProperty("java.class.path"), ReducedRuntimeProbe.class.getName())
        .redirectErrorStream(true)
        .redirectOutput(log)
        .start();

    if (!probe.waitFor(PROBE_TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
      probe.destroyForcibly();
      Assert.fail("With only [" + modules + "] the probe did not finish in " + PROBE_TIMEOUT_MINUTES + " minutes:\n"
          + read(log));
    }
    Assert.assertEquals("With only [" + modules + "]:\n" + read(log), 0, probe.exitValue());
  }

  private static String read(File log) throws IOException {
    return new String(Files.readAllBytes(log.toPath()), "UTF-8");
  }
}
