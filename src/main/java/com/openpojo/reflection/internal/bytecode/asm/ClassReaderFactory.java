/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.reflection.internal.bytecode.asm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.java.Java;
import org.objectweb.asm.ClassReader;

/**
 * @author oshoukry
 */
public class ClassReaderFactory {

  private ClassReaderFactory() {
    throw new UnsupportedOperationException(ClassReaderFactory.class.getName() + " should not be constructed!");
  }

  /**
   * Reads the class file's bytes, so no code of the class runs. An Error, as when ASM cannot be linked to or memory
   * runs out, is not wrapped.
   */
  public static ClassReader getClassReader(Class clazz) {
    try {
      return new ClassReader(readClassFile(clazz));
    } catch (Exception unreadable) {
      throw ReflectionException.getInstance("Failed to create ClassReader for class [" + clazz + "]", unreadable);
    }
  }

  /**
   * ASM's ClassReader reads a stream it is given without closing it.
   */
  private static byte[] readClassFile(Class<?> clazz) throws IOException {
    final InputStream classFile = clazz.getResourceAsStream(Java.PATH_DELIMITER
        + clazz.getName().replace(Java.PACKAGE_DELIMITER, Java.PATH_DELIMITER) + Java.CLASS_EXTENSION);
    if (classFile == null)
      throw new IOException("No class file found");
    try {
      final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      final byte[] buffer = new byte[8192];
      for (int read = classFile.read(buffer); read != -1; read = classFile.read(buffer))
        bytes.write(buffer, 0, read);
      return bytes.toByteArray();
    } finally {
      classFile.close();
    }
  }

}
