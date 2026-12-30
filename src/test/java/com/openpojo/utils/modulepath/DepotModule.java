/*
 * Copyright (c) 2010-2027 Osman Shoukry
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
import java.nio.file.Paths;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import com.openpojo.utils.modulepath.depot.Checks;
import com.openpojo.utils.modulepath.depot.model.Crate;
import com.openpojo.utils.modulepath.depot.model.CrateCheck;
import com.openpojo.utils.modulepath.depot.model.inner.Label;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The {@code depot} module, laid out as a build tool lays out a project whose main code has a
 * {@code module-info.java}: the main code, {@link Crate} and {@link Label} with a descriptor that exports the package
 * of {@link Crate} and does not name OpenPojo, apart from the test folder, {@link CrateCheck} in the package of
 * {@link Crate} and the program {@link Checks}.
 * <p>
 * The classes are compiled with the other test classes, for Java 8; only the descriptor, which Java 8 cannot compile,
 * is written here.
 */
public final class DepotModule {
  public static final String NAME = "depot";
  public static final String PROGRAM = Checks.class.getName();
  public static final String MODEL_PACKAGE = Checks.MODEL_PACKAGE;
  public static final String INNER_PACKAGE = Label.class.getPackage().getName();
  private static final String DESCRIPTOR = "module-info.class";

  private DepotModule() {
  }

  /**
   * @param directory
   *     the directory to fill.
   * @return the directory, holding the main code and its descriptor: an entry for a module path.
   */
  public static File writeMainCodeTo(File directory) throws IOException {
    for (Class<?> type : mainCode())
      write(type, directory);
    Files.write(new File(directory, DESCRIPTOR).toPath(), descriptor());
    return directory;
  }

  /**
   * @param directory
   *     where to write the jar.
   * @return a jar of the main code and its descriptor that has an entry for each file and none for a folder.
   */
  public static File writeMainCodeAsJarTo(File directory) throws IOException {
    File jar = new File(directory, NAME + ".jar");
    JarOutputStream out = new JarOutputStream(new FileOutputStream(jar));
    try {
      out.putNextEntry(new JarEntry(DESCRIPTOR));
      out.write(descriptor());
      out.closeEntry();
      for (Class<?> type : mainCode()) {
        out.putNextEntry(new JarEntry(pathOf(type)));
        out.write(bytesOf(type));
        out.closeEntry();
      }
    } finally {
      out.close();
    }
    return jar;
  }

  /**
   * @param directory
   *     the directory to fill.
   * @return the directory, holding the test folder's classes: the class in the main code's package and the program.
   */
  public static File writeTestFolderTo(File directory) throws IOException {
    write(CrateCheck.class, directory);
    return writeProgramTo(directory);
  }

  /**
   * @param directory
   *     the directory to fill.
   * @return the directory, holding the program alone.
   */
  public static File writeProgramTo(File directory) throws IOException {
    write(Checks.class, directory);
    return directory;
  }

  private static Class<?>[] mainCode() {
    return new Class<?>[] { Crate.class, Label.class };
  }

  private static void write(Class<?> type, File directory) throws IOException {
    File file = new File(directory, pathOf(type));
    Files.createDirectories(file.getParentFile().toPath());
    Files.write(file.toPath(), bytesOf(type));
  }

  private static String pathOf(Class<?> type) {
    return type.getName().replace('.', '/') + ".class";
  }

  private static byte[] bytesOf(Class<?> type) throws IOException {
    try {
      return Files.readAllBytes(Paths.get(type.getResource(type.getSimpleName() + ".class").toURI()));
    } catch (URISyntaxException unexpected) {
      throw new IllegalStateException(unexpected);
    }
  }

  /**
   * @return the class file of {@code module depot { exports <the model package>; }}.
   */
  private static byte[] descriptor() {
    ClassWriter writer = new ClassWriter(0);
    writer.visit(Opcodes.V9, Opcodes.ACC_MODULE, "module-info", null, null, null);
    ModuleVisitor module = writer.visitModule(NAME, 0, null);
    module.visitRequire("java.base", Opcodes.ACC_MANDATED, null);
    module.visitExport(MODEL_PACKAGE.replace('.', '/'), 0);
    module.visitEnd();
    writer.visitEnd();
    return writer.toByteArray();
  }
}
