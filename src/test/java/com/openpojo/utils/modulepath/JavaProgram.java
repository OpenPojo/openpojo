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

package com.openpojo.utils.modulepath;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.Assert;

/**
 * Runs a program in a JVM of its own, the {@code java} of the JVM that asks, and reads the rows it printed.
 */
public final class JavaProgram {
  private static final int TIMEOUT_MINUTES = 2;

  private JavaProgram() {
  }

  /**
   * Starts a JVM with the arguments, waits for it, and fails when it does not end well.
   *
   * @param log
   *     the file the program's output goes to.
   * @param arguments
   *     what follows {@code java} on the command line.
   * @return what the program printed.
   */
  public static String run(File log, String... arguments) throws IOException, InterruptedException {
    List<String> command = new ArrayList<String>();
    command.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getPath());
    command.addAll(Arrays.asList(arguments));

    Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log).start();
    if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
      process.destroyForcibly();
      Assert.fail(command + " did not finish in " + TIMEOUT_MINUTES + " minutes:\n" + read(log));
    }
    String output = read(log);
    Assert.assertEquals(command + " printed:\n" + output, 0, process.exitValue());
    return output;
  }

  /**
   * @param output
   *     what a program printed.
   * @param start
   *     what a row starts with.
   * @param separator
   *     what stands between a row's label and what it says.
   * @return what each row says, by the row's label.
   */
  public static Map<String, String> rows(String output, String start, String separator) {
    Map<String, String> rows = new LinkedHashMap<String, String>();
    for (String line : output.split("\\r?\\n")) {
      int at = line.indexOf(separator);
      if (line.startsWith(start) && at > 0)
        rows.put(line.substring(start.length(), at), line.substring(at + separator.length()));
    }
    return rows;
  }

  private static String read(File log) throws IOException {
    return new String(Files.readAllBytes(log.toPath()), "UTF-8");
  }
}
