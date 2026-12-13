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

package com.openpojo.utils.jdk;

import java.lang.reflect.Field;

/**
 * Tells whether this runtime lets code on the class path reflect into a type.
 * <p>
 * From JDK 16 on, strong encapsulation refuses setAccessible on packages a module does not open, for example
 * javax.management or sun.security.krb5. Tests that sweep every registered type use this to leave out the types
 * the runtime seals off; each of those types keeps its own test, which M3 turns into a clean-degradation test.
 */
public final class JdkEncapsulation {

  private JdkEncapsulation() {
    throw new UnsupportedOperationException(JdkEncapsulation.class.getName() + " should not be constructed!");
  }

  /**
   * @param type the type to check.
   * @return true when every field of the type and its superclasses can be made accessible on this runtime.
   */
  public static boolean isOpen(Class<?> type) {
    for (Class<?> current = type; current != null; current = current.getSuperclass()) {
      for (Field field : current.getDeclaredFields()) {
        try {
          field.setAccessible(true);
        } catch (RuntimeException sealedOff) {
          return false;
        }
      }
    }
    return true;
  }

  /**
   * Runs an action that needs a package the JDK does not open, and checks it fails with a message naming the
   * --add-opens flag that would open it.
   *
   * @param flag   the start of the expected flag, for example "--add-opens java.security.jgss/sun.security.krb5".
   * @param action the action to run.
   */
  public static void assertRefusedNaming(String flag, Runnable action) {
    try {
      action.run();
    } catch (RuntimeException | AssertionError refused) {
      for (Throwable cause = refused; cause != null; cause = cause.getCause()) {
        if (cause.getMessage() != null && cause.getMessage().contains(flag))
          return;
      }
      throw new AssertionError("Expected a failure naming [" + flag + "], got: " + refused, refused);
    }
    throw new AssertionError("Expected a failure naming [" + flag + "], but the action succeeded");
  }
}
