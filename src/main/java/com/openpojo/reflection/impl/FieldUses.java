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

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.java.bytecode.asm.ASMDetector;
import com.openpojo.reflection.java.bytecode.asm.FieldAccessReader;

/**
 * Whether a method uses a field, read from its bytecode when ASM 9 is on the classpath. Without it, or when OpenPojo's
 * class loader cannot reach it, every method is taken to use the field. This class names no ASM type, so it loads
 * without ASM.
 */
final class FieldUses {
  private static final boolean ASM_USABLE =
      ASMDetector.getInstance().isASMLoaded() && ASMDetector.getInstance().isASM9();

  private FieldUses() {
    throw new UnsupportedOperationException(FieldUses.class.getName() + " should not be constructed!");
  }

  /**
   * @return false only when ASM shows that the method never reads the field.
   */
  static boolean mayRead(Field field, PojoMethod pojoMethod) {
    return mayRead(field, pojoMethod, ASM_USABLE);
  }

  static boolean mayRead(Field field, PojoMethod pojoMethod, boolean asmUsable) {
    if (!asmUsable)
      return true;
    try {
      return FieldAccessReader.reads(field, pojoMethod.getName(), pojoMethod.getParameterTypes());
    } catch (LinkageError asmOutOfReach) {
      return takenToUse(field, pojoMethod, asmOutOfReach);
    }
  }

  /**
   * @return false only when ASM shows that the method never writes the field.
   */
  static boolean mayWrite(Field field, PojoMethod pojoMethod) {
    return mayWrite(field, pojoMethod, ASM_USABLE);
  }

  static boolean mayWrite(Field field, PojoMethod pojoMethod, boolean asmUsable) {
    if (!asmUsable)
      return true;
    try {
      return FieldAccessReader.writes(field, pojoMethod.getName(), pojoMethod.getParameterTypes());
    } catch (LinkageError asmOutOfReach) {
      return takenToUse(field, pojoMethod, asmOutOfReach);
    }
  }

  /**
   * ASM is looked for through the thread's context class loader, while FieldAccessReader links to it through
   * OpenPojo's own: when only the context class loader sees ASM, it cannot be used here.
   */
  private static boolean takenToUse(Field field, PojoMethod pojoMethod, LinkageError asmOutOfReach) {
    LoggerFactory.getLogger(FieldUses.class).debug(
        "ASM is out of OpenPojo's class loader's reach, so method=[{0}] is taken to use field=[{1}]: {2}",
        pojoMethod.getName(), field.getName(), asmOutOfReach);
    return true;
  }
}
