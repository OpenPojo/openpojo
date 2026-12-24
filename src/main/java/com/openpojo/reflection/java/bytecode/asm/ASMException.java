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

package com.openpojo.reflection.java.bytecode.asm;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * A failure of OpenPojo's use of ASM, which generates a subclass of an abstract class and reads the bytecode of
 * accessors. {@link ASMNotLoadedException} says there is no ASM OpenPojo can use; {@link ASMReadException} says
 * ASM could not open a class. The static methods make each of them, to throw after a static import:
 * {@code throw asmReadException(message, cause)}.
 */
public abstract class ASMException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * @param message
   *     The description of the exception.
   * @return An exception that says there is no ASM OpenPojo can use.
   */
  public static ASMNotLoadedException asmNotLoadedException(final String message) {
    return ASMNotLoadedException.getInstance(message);
  }

  /**
   * @param message
   *     The description of the exception.
   * @param cause
   *     The cause of the exception.
   * @return An exception that says there is no ASM OpenPojo can use.
   */
  public static ASMNotLoadedException asmNotLoadedException(final String message, final Throwable cause) {
    return ASMNotLoadedException.getInstance(message, cause);
  }

  /**
   * @param message
   *     The description of the exception.
   * @param cause
   *     What was thrown while opening the class.
   * @return An exception that says ASM could not open a class.
   */
  public static ASMReadException asmReadException(final String message, final Throwable cause) {
    return ASMReadException.getInstance(message, cause);
  }

  /**
   * @param message
   *     The description of the exception.
   */
  protected ASMException(final String message) {
    super(message);
  }

  /**
   * @param message
   *     The description of the exception.
   * @param cause
   *     The cause of the exception.
   */
  protected ASMException(final String message, final Throwable cause) {
    super(message, cause);
  }

  /**
   * Finds the failure of ASM, which can arrive wrapped, for example when an abstract class is a constructor argument.
   * Code that recovers from a failure to build an instance should rethrow this one, so the validation fails instead
   * of skipping a check.
   *
   * @param failure
   *     The failure to look through, with its causes.
   * @return The outermost ASMException in the cause chain, or null if there is none.
   */
  public static ASMException findIn(final Throwable failure) {
    Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
    for (Throwable cause = failure; cause != null && seen.add(cause); cause = cause.getCause()) {
      if (cause instanceof ASMException)
        return (ASMException) cause;
    }
    return null;
  }
}
