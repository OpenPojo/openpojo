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
import com.openpojo.reflection.java.bytecode.asm.ASMDetector;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.java.bytecode.asm.FieldAccessReader;

/**
 * Whether a method reads a field, from its bytecode, for {@code ValidatorBuilder.withAccessorsCheckedByBytecode()}.
 * It needs ASM 9 and fails without it. This class names no ASM type, so it loads without ASM.
 */
final class FieldUses {
  private static final boolean ASM_LOADED = ASMDetector.getInstance().isASMLoaded();
  private static final boolean ASM_IS_ASM9 = ASM_LOADED && ASMDetector.getInstance().isASM9();
  private static final String ASM_VERSION = ASMDetector.getInstance().getVersion().getVersion();

  private FieldUses() {
    throw new UnsupportedOperationException(FieldUses.class.getName() + " should not be constructed!");
  }

  /**
   * @return true when the method's bytecode reads the field.
   * @throws ASMNotLoadedException
   *     when ASM 9 is not on the classpath, or OpenPojo's class loader cannot reach it.
   */
  static boolean reads(Field field, PojoMethod pojoMethod) {
    return reads(field, pojoMethod, ASM_LOADED, ASM_IS_ASM9, ASM_VERSION);
  }

  static boolean reads(Field field, PojoMethod pojoMethod, boolean asmLoaded, boolean asm9, String asmVersion) {
    if (!asmLoaded)
      throw ASMNotLoadedException.getInstance(cannotRead(field, pojoMethod) + "ASM is not on the classpath. Add ASM 9.x"
          + " (org.ow2.asm:asm) to the test classpath, or validate without withAccessorsCheckedByBytecode()");
    if (!asm9)
      throw ASMNotLoadedException.getInstance(cannotRead(field, pojoMethod) + "found [" + (asmVersion == null
          ? "an unreadable version" : asmVersion) + "] of ASM. Replace it with ASM 9.x (org.ow2.asm:asm), or validate"
          + " without withAccessorsCheckedByBytecode()");
    try {
      return FieldAccessReader.reads(field, pojoMethod.getName(), pojoMethod.getParameterTypes());
    } catch (LinkageError asmOutOfReach) {
      final ASMNotLoadedException failure = ASMNotLoadedException.getInstance(cannotRead(field, pojoMethod)
          + "ASM is out of the reach of OpenPojo's class loader, though the thread's context class loader sees it. Put"
          + " ASM 9.x (org.ow2.asm:asm) next to OpenPojo, or validate without withAccessorsCheckedByBytecode()");
      failure.initCause(asmOutOfReach);
      throw failure;
    }
  }

  private static String cannotRead(Field field, PojoMethod pojoMethod) {
    return "Cannot read the bytecode of [" + field.getDeclaringClass().getName() + "." + pojoMethod.getName()
        + "] to tell whether it is the getter of field [" + field.getName() + "]: ";
  }
}
