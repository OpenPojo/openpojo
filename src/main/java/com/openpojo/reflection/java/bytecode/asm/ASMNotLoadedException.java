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

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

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

  /**
   * Finds the refusal to generate a subclass for want of a usable ASM, which can arrive wrapped, for example when an
   * abstract class is a constructor argument. Code that recovers from a failure to build an instance should rethrow
   * this one, so the validation fails instead of skipping a check.
   *
   * @param failure
   *     The failure to look through, with its causes.
   * @return The ASMNotLoadedException in the cause chain, or null if there is none.
   */
  public static ASMNotLoadedException findIn(Throwable failure) {
    Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
    for (Throwable cause = failure; cause != null && seen.add(cause); cause = cause.getCause()) {
      if (cause instanceof ASMNotLoadedException)
        return (ASMNotLoadedException) cause;
    }
    return null;
  }
}
