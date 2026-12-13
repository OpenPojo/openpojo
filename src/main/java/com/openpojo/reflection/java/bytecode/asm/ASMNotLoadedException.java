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

package com.openpojo.reflection.java.bytecode.asm;

/**
 * @author oshoukry
 */
public class ASMNotLoadedException extends RuntimeException {

  private ASMNotLoadedException() {
    this("ASM 9.x (org.ow2.asm:asm) is required, see https://asm.ow2.io/");
  }

  private ASMNotLoadedException(String message) {
    super(message);
  }

  public static ASMNotLoadedException getInstance() {
    return new ASMNotLoadedException();
  }

  public static ASMNotLoadedException getInstance(String message) {
    return new ASMNotLoadedException(message);
  }
}
