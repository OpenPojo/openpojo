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

package com.openpojo.reflection.internal.impl;

import java.lang.reflect.Field;

import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.internal.bytecode.asm.ASMRequirement;
import com.openpojo.reflection.internal.bytecode.asm.FieldAccessReader;
import com.openpojo.reflection.internal.version.Version;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;

import static com.openpojo.reflection.java.bytecode.asm.ASMException.asmNotLoadedException;
import static com.openpojo.reflection.java.bytecode.asm.ASMException.asmReadException;

/**
 * Whether a method reads or writes a field, from its bytecode, for
 * {@code ValidatorBuilder.withAccessorsCheckedByBytecode()}. It needs ASM 9 and fails without it. This class names no
 * ASM type, so it loads without ASM.
 */
final class FieldUses {
  private static final String WITHOUT_THE_BYTECODE_CHECK = ", or validate without withAccessorsCheckedByBytecode()";
  private static final ASMCheck ASM_ON_THE_CLASSPATH = new ASMCheck() {
    public void require(String cannotRead) {
      ASMRequirement.require(cannotRead, WITHOUT_THE_BYTECODE_CHECK);
    }
  };

  private FieldUses() {
    throw new UnsupportedOperationException(FieldUses.class.getName() + " should not be constructed!");
  }

  /**
   * @return true when the method's bytecode reads the field, as {@code FieldAccessReader.reads} tells.
   * @throws ASMNotLoadedException
   *     when ASM 9 is not on the classpath, or OpenPojo's class loader cannot reach it.
   * @throws ASMReadException
   *     when ASM cannot open the class file of the field's class.
   */
  static boolean reads(Field field, PojoMethod pojoMethod) {
    return uses(true, field, pojoMethod, ASM_ON_THE_CLASSPATH);
  }

  /**
   * @return true when the method's bytecode writes the field or makes an instance of its class, as
   * {@code FieldAccessReader.writes} tells.
   * @throws ASMNotLoadedException
   *     when ASM 9 is not on the classpath, or OpenPojo's class loader cannot reach it.
   * @throws ASMReadException
   *     when ASM cannot open the class file of the field's class.
   */
  static boolean writes(Field field, PojoMethod pojoMethod) {
    return uses(false, field, pojoMethod, ASM_ON_THE_CLASSPATH);
  }

  /**
   * As {@link #reads(Field, PojoMethod)}, with the ASM found given.
   */
  static boolean reads(Field field, PojoMethod pojoMethod, boolean asmLoaded, Version asmVersion,
                       boolean asmIsASM9) {
    return uses(true, field, pojoMethod, asmFound(asmLoaded, asmVersion, asmIsASM9));
  }

  /**
   * As {@link #writes(Field, PojoMethod)}, with the ASM found given.
   */
  static boolean writes(Field field, PojoMethod pojoMethod, boolean asmLoaded, Version asmVersion,
                        boolean asmIsASM9) {
    return uses(false, field, pojoMethod, asmFound(asmLoaded, asmVersion, asmIsASM9));
  }

  private static boolean uses(boolean reads, Field field, PojoMethod pojoMethod, ASMCheck asm) {
    final String cannotRead = cannotRead(field, pojoMethod, reads ? "getter" : "setter");
    asm.require(cannotRead);
    try {
      return reads ? FieldAccessReader.reads(field, pojoMethod.getName(), pojoMethod.getParameterTypes())
          : FieldAccessReader.writes(field, pojoMethod.getName(), pojoMethod.getParameterTypes());
    } catch (ASMReadException cannotOpen) {
      throw asmReadException(cannotRead + cannotOpen.getMessage() + WITHOUT_THE_BYTECODE_CHECK, cannotOpen);
    } catch (LinkageError cannotLinkASM) {
      throw cannotLink(cannotRead, cannotLinkASM);
    }
  }

  private static ASMCheck asmFound(final boolean asmLoaded, final Version asmVersion, final boolean asmIsASM9) {
    return new ASMCheck() {
      public void require(String cannotRead) {
        ASMRequirement.require(cannotRead, WITHOUT_THE_BYTECODE_CHECK, asmLoaded, asmVersion, asmIsASM9);
      }
    };
  }

  /**
   * Fails when the ASM that the bytecode check needs is not found.
   */
  private interface ASMCheck {
    void require(String cannotRead);
  }

  private static String cannotRead(Field field, PojoMethod pojoMethod, String accessor) {
    return "Cannot read the bytecode of [" + field.getDeclaringClass().getName() + "." + pojoMethod.getName()
        + "] to tell whether it is the " + accessor + " of field [" + field.getName() + "]: ";
  }

  /**
   * ASM was found on the classpath, so a class of ASM OpenPojo cannot link to is out of the reach of its class loader,
   * though the thread's context class loader sees it. Any other error is reported as it is.
   */
  static ASMNotLoadedException cannotLink(String cannotRead, LinkageError cannotLinkASM) {
    final String message = String.valueOf(cannotLinkASM.getMessage());
    if (message.contains("org/objectweb/asm") || message.contains("org.objectweb.asm"))
      return asmNotLoadedException(cannotRead + "ASM is out of the reach of OpenPojo's class loader,"
          + " though the thread's context class loader sees it. Put ASM 9.x (org.ow2.asm:asm) next to OpenPojo"
          + WITHOUT_THE_BYTECODE_CHECK, cannotLinkASM);
    return asmNotLoadedException(cannotRead + "OpenPojo cannot link to ASM: " + cannotLinkASM
        + ". Put one ASM 9.x (org.ow2.asm:asm) next to OpenPojo" + WITHOUT_THE_BYTECODE_CHECK, cannotLinkASM);
  }
}
