/*
 * Copyright (c) 2010-2027 Osman Shoukry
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
 * There is no ASM OpenPojo can use: none on the classpath, one of another major version, or one OpenPojo cannot
 * link to.
 *
 * @author oshoukry
 */
public class ASMNotLoadedException extends ASMException {
  private static final long serialVersionUID = 1L;

  private ASMNotLoadedException() {
    this("ASM 9.x (org.ow2.asm:asm) is required, see https://asm.ow2.io/");
  }

  private ASMNotLoadedException(String message) {
    super(message);
  }

  private ASMNotLoadedException(String message, Throwable cause) {
    super(message, cause);
  }

  public static ASMNotLoadedException getInstance() {
    return new ASMNotLoadedException();
  }

  public static ASMNotLoadedException getInstance(String message) {
    return new ASMNotLoadedException(message);
  }

  public static ASMNotLoadedException getInstance(String message, Throwable cause) {
    return new ASMNotLoadedException(message, cause);
  }
}
