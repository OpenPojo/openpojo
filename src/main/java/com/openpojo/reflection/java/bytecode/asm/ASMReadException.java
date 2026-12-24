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

/**
 * ASM could not open a class: its class file is of a Java release newer than the ASM on the classpath reads, or the
 * class has no class file to read. The cause is what was thrown while opening it.
 */
public class ASMReadException extends ASMException {

  private static final long serialVersionUID = 1L;

  /**
   * Construct an Exception with message.
   *
   * @param message
   *     The description of the exception.
   * @return An instance of the Exception.
   */
  public static ASMReadException getInstance(final String message) {
    return new ASMReadException(message);
  }

  /**
   * Construct an Exception with message and cause.
   *
   * @param message
   *     The description of the exception.
   * @param cause
   *     What was thrown while opening the class.
   * @return An instance of the Exception.
   */
  public static ASMReadException getInstance(final String message, final Throwable cause) {
    return new ASMReadException(message, cause);
  }

  private ASMReadException(final String message) {
    super(message);
  }

  private ASMReadException(final String message, final Throwable cause) {
    super(message, cause);
  }
}
