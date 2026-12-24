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
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import com.openpojo.utils.modulepath.shop.Main;
import com.openpojo.utils.modulepath.shop.model.Item;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.ModuleVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The {@code shop} module: the test classes of the package of {@link Main} and below, with a module descriptor that
 * requires OpenPojo and exports the package of {@link Item} without opening it. So OpenPojo sees the classes of that
 * package and may call what is public in them, and the JDK refuses to let it reach what is not, as their private
 * fields.
 * <p>
 * The classes are compiled with the other test classes, for Java 8; only the descriptor, which Java 8 cannot compile,
 * is written here.
 */
public final class ShopModule {
  public static final String NAME = "shop";
  public static final String MAIN_CLASS = Main.class.getName();
  public static final String MODEL_PACKAGE = Item.class.getPackage().getName();

  private ShopModule() {
  }

  /**
   * Writes the module's classes and its descriptor into the directory, which can then go on a module path.
   *
   * @param directory
   *     the directory to fill; it is created when missing.
   * @return the directory.
   */
  public static File writeTo(File directory) throws IOException {
    String mainPackage = Main.class.getPackage().getName().replace('.', '/');
    copyClasses(new File(testClasses(), mainPackage), new File(directory, mainPackage));
    Files.write(new File(directory, "module-info.class").toPath(), descriptor());
    return directory;
  }

  private static File testClasses() {
    try {
      return new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    } catch (URISyntaxException unexpected) {
      throw new IllegalStateException(unexpected);
    }
  }

  private static void copyClasses(File from, File to) throws IOException {
    Files.createDirectories(to.toPath());
    File[] entries = from.listFiles();
    if (entries == null)
      throw new IOException("Not a directory of test classes: " + from);
    for (File entry : entries) {
      if (entry.isDirectory())
        copyClasses(entry, new File(to, entry.getName()));
      else if (entry.getName().endsWith(".class"))
        Files.copy(entry.toPath(), new File(to, entry.getName()).toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
  }

  /**
   * @return the class file of {@code module shop { requires com.openpojo; exports <the model package>; }}.
   */
  private static byte[] descriptor() {
    ClassWriter writer = new ClassWriter(0);
    writer.visit(Opcodes.V9, Opcodes.ACC_MODULE, "module-info", null, null, null);
    ModuleVisitor module = writer.visitModule(NAME, 0, null);
    module.visitRequire("java.base", Opcodes.ACC_MANDATED, null);
    module.visitRequire(OpenPojoJar.MODULE_NAME, 0, null);
    module.visitExport(MODEL_PACKAGE.replace('.', '/'), 0);
    module.visitEnd();
    writer.visitEnd();
    return writer.toByteArray();
  }
}
