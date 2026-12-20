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

package com.openpojo.reflection.impl;

import java.lang.reflect.Field;

import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.java.bytecode.asm.ASMRequirement;
import com.openpojo.reflection.java.bytecode.asm.FieldAccessReader;
import com.openpojo.reflection.java.version.Version;

/**
 * Whether a method reads or writes a field, from its bytecode, for
 * {@code ValidatorBuilder.withAccessorsCheckedByBytecode()}. It needs ASM 9 and fails without it. This class names no
 * ASM type, so it loads without ASM.
 */
final class FieldUses {
  private static final String WITHOUT_THE_BYTECODE_CHECK = ", or validate without withAccessorsCheckedByBytecode()";

  private FieldUses() {
    throw new UnsupportedOperationException(FieldUses.class.getName() + " should not be constructed!");
  }

  /**
   * @return true when the method's bytecode reads the field, as {@code FieldAccessReader.reads} tells.
   * @throws ASMNotLoadedException
   *     when ASM 9 is not on the classpath, or OpenPojo's class loader cannot reach it.
   */
  static boolean reads(Field field, PojoMethod pojoMethod) {
    final String cannotRead = cannotRead(field, pojoMethod, "getter");
    ASMRequirement.require(cannotRead, WITHOUT_THE_BYTECODE_CHECK);
    try {
      return FieldAccessReader.reads(field, pojoMethod.getName(), pojoMethod.getParameterTypes());
    } catch (LinkageError asmOutOfReach) {
      throw outOfReach(cannotRead, asmOutOfReach);
    }
  }

  /**
   * @return true when the method's bytecode writes the field or makes an instance of its class, as
   * {@code FieldAccessReader.writes} tells.
   * @throws ASMNotLoadedException
   *     when ASM 9 is not on the classpath, or OpenPojo's class loader cannot reach it.
   */
  static boolean writes(Field field, PojoMethod pojoMethod) {
    final String cannotRead = cannotRead(field, pojoMethod, "setter");
    ASMRequirement.require(cannotRead, WITHOUT_THE_BYTECODE_CHECK);
    try {
      return FieldAccessReader.writes(field, pojoMethod.getName(), pojoMethod.getParameterTypes());
    } catch (LinkageError asmOutOfReach) {
      throw outOfReach(cannotRead, asmOutOfReach);
    }
  }

  static boolean reads(Field field, PojoMethod pojoMethod, boolean asmLoaded, Version asmVersion,
                       boolean asmIsASM9) {
    ASMRequirement.require(cannotRead(field, pojoMethod, "getter"), WITHOUT_THE_BYTECODE_CHECK, asmLoaded,
        asmVersion, asmIsASM9);
    return reads(field, pojoMethod);
  }

  static boolean writes(Field field, PojoMethod pojoMethod, boolean asmLoaded, Version asmVersion,
                        boolean asmIsASM9) {
    ASMRequirement.require(cannotRead(field, pojoMethod, "setter"), WITHOUT_THE_BYTECODE_CHECK, asmLoaded,
        asmVersion, asmIsASM9);
    return writes(field, pojoMethod);
  }

  private static String cannotRead(Field field, PojoMethod pojoMethod, String accessor) {
    return "Cannot read the bytecode of [" + field.getDeclaringClass().getName() + "." + pojoMethod.getName()
        + "] to tell whether it is the " + accessor + " of field [" + field.getName() + "]: ";
  }

  private static ASMNotLoadedException outOfReach(String cannotRead, LinkageError asmOutOfReach) {
    final ASMNotLoadedException failure = ASMNotLoadedException.getInstance(cannotRead + "ASM is out of the reach of"
        + " OpenPojo's class loader, though the thread's context class loader sees it. Put ASM 9.x (org.ow2.asm:asm)"
        + " next to OpenPojo" + WITHOUT_THE_BYTECODE_CHECK);
    failure.initCause(asmOutOfReach);
    return failure;
  }
}
