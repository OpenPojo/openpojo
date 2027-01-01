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

package com.openpojo.reflection.internal.bytecode.asm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import com.openpojo.reflection.internal.runtime.Java;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import org.objectweb.asm.ClassReader;

import static com.openpojo.reflection.java.bytecode.asm.ASMException.asmReadException;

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
   *
   * @throws ASMReadException
   *     when the class cannot be opened, whatever the reason: its class file is of a Java release newer than this
   *     ASM reads, or it has no class file, as a class defined at run time.
   */
  public static ClassReader getClassReader(Class clazz) {
    try {
      return new ClassReader(readClassFile(clazz));
    } catch (IllegalArgumentException refusedByASM) {
      throw cannotOpen(clazz, refusedByASM, ". Put an ASM 9 that reads this class file on the test classpath");
    } catch (Exception unreadable) {
      throw cannotOpen(clazz, unreadable, "");
    }
  }

  /**
   * ASM's ClassReader throws an IllegalArgumentException for a class file newer than it reads: ASM 9.0 stops at
   * Java 16's.
   */
  private static ASMReadException cannotOpen(Class<?> clazz, Exception unreadable, String whatToDo) {
    return asmReadException("Cannot open [" + clazz + "] with ASM [" + asmVersionFound() + "]: "
        + unreadable + whatToDo, unreadable);
  }

  /**
   * The version of the ASM that refused the class, from the jar its ClassReader came from.
   */
  private static String asmVersionFound() {
    return versionOf(ClassReader.class.getPackage());
  }

  static String versionOf(Package asm) {
    if (asm == null || asm.getImplementationVersion() == null)
      return "an unreadable version";
    return asm.getImplementationVersion();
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
