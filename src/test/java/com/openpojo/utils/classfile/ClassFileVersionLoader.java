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

package com.openpojo.utils.classfile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * Defines copies of classes, and serves the class file of some of them with another version in its header: the way a
 * class compiled for a Java release newer than ASM reads looks to ASM. Or serves none for them, as for a class
 * defined at run time. The JVM defines each copy from the real bytes, so this works on every JDK.
 */
public final class ClassFileVersionLoader extends ClassLoader {
  /** In place of a version: the classes have no class file. */
  public static final int NO_CLASS_FILE = -1;
  private final int majorVersion;
  private final Set<String> copied = new HashSet<String>();
  private final Set<String> relabelled = new HashSet<String>();

  /**
   * @param majorVersion
   *     the class file version to serve, 99 for one no ASM reads, or {@link #NO_CLASS_FILE}.
   * @param relabelled
   *     the classes whose class file is served with that version.
   */
  public ClassFileVersionLoader(int majorVersion, Class<?>... relabelled) {
    super(ClassFileVersionLoader.class.getClassLoader());
    this.majorVersion = majorVersion;
    for (Class<?> template : relabelled) {
      this.copied.add(template.getName());
      this.relabelled.add(classFileOf(template.getName()));
    }
  }

  /**
   * @return this loader's copy of the class, linked to this loader's copies of the classes it names.
   */
  public Class<?> copyOf(Class<?> template) throws ClassNotFoundException {
    copied.add(template.getName());
    return loadClass(template.getName());
  }

  @Override
  protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
    if (!copied.contains(name))
      return super.loadClass(name, resolve);
    synchronized (getClassLoadingLock(name)) {
      Class<?> copy = findLoadedClass(name);
      if (copy == null) {
        byte[] bytes = read(getParent().getResourceAsStream(classFileOf(name)));
        copy = defineClass(name, bytes, 0, bytes.length);
      }
      return copy;
    }
  }

  @Override
  public InputStream getResourceAsStream(String name) {
    if (!relabelled.contains(name))
      return super.getResourceAsStream(name);
    if (majorVersion == NO_CLASS_FILE)
      return null;
    byte[] bytes = read(super.getResourceAsStream(name));
    bytes[6] = (byte) (majorVersion >> 8);
    bytes[7] = (byte) majorVersion;
    return new ByteArrayInputStream(bytes);
  }

  private static String classFileOf(String className) {
    return className.replace('.', '/') + ".class";
  }

  private static byte[] read(InputStream in) {
    try {
      try {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        for (int read = in.read(buffer); read != -1; read = in.read(buffer))
          out.write(buffer, 0, read);
        return out.toByteArray();
      } finally {
        in.close();
      }
    } catch (IOException unreadable) {
      throw new IllegalStateException(unreadable);
    }
  }
}
