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

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;

import com.openpojo.reflection.java.runtime.JavaRuntime;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

/**
 * Starts OpenPojo on a JDK with optional modules left out, the way a jlink image would ship it.
 */
public class ReducedRuntimeTest {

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
    String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
    Process probe = new ProcessBuilder(java, "--limit-modules", modules,
        "-cp", System.getProperty("java.class.path"), ReducedRuntimeProbe.class.getName())
        .redirectErrorStream(true)
        .start();

    StringBuilder output = new StringBuilder();
    BufferedReader reader = new BufferedReader(new InputStreamReader(probe.getInputStream(), "UTF-8"));
    try {
      for (String line = reader.readLine(); line != null; line = reader.readLine())
        output.append(line).append('\n');
    } finally {
      reader.close();
    }
    Assert.assertEquals("With only [" + modules + "]:\n" + output, 0, probe.waitFor());
  }
}
