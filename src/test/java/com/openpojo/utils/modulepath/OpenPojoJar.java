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
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import com.openpojo.validation.ValidatorBuilder;

/**
 * OpenPojo as a jar for the module path. The tests run before the jar is packaged, so its classes are put in a jar
 * here, under the module name the packaged jar's manifest gives it.
 */
public final class OpenPojoJar {
  public static final String MODULE_NAME = "com.openpojo";

  private OpenPojoJar() {
  }

  /**
   * @param directory
   *     where to write the jar.
   * @return a jar of the OpenPojo classes this JVM runs, named {@value #MODULE_NAME} on a module path; the jar they
   * were loaded from, when they came from one.
   */
  public static File in(File directory) throws IOException {
    File classes = openPojoClasses();
    if (classes.isFile())
      return classes;

    Manifest manifest = new Manifest();
    manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
    manifest.getMainAttributes().putValue("Automatic-Module-Name", MODULE_NAME);
    File jar = new File(directory, "openpojo.jar");
    JarOutputStream out = new JarOutputStream(new FileOutputStream(jar), manifest);
    try {
      add(classes, "", out);
    } finally {
      out.close();
    }
    return jar;
  }

  private static File openPojoClasses() {
    try {
      return new File(ValidatorBuilder.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    } catch (URISyntaxException unexpected) {
      throw new IllegalStateException(unexpected);
    }
  }

  private static void add(File directory, String path, JarOutputStream out) throws IOException {
    File[] entries = directory.listFiles();
    if (entries == null)
      throw new IOException("Not a directory of classes: " + directory);
    for (File entry : entries) {
      if (entry.isDirectory()) {
        add(entry, path + entry.getName() + "/", out);
      } else if (entry.getName().endsWith(".class")) {
        out.putNextEntry(new JarEntry(path + entry.getName()));
        Files.copy(entry.toPath(), out);
        out.closeEntry();
      }
    }
  }
}
