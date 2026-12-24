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

import org.junit.Assert;
import org.junit.Test;

public class ASMReadExceptionTest {

  @Test
  public void carriesItsMessage() {
    ASMReadException unreadable = ASMReadException.getInstance("cannot open");

    Assert.assertEquals("cannot open", unreadable.getMessage());
    Assert.assertNull(unreadable.getCause());
  }

  @Test
  public void carriesItsMessageAndWhatASMThrew() {
    Throwable fromASM = new IllegalArgumentException("Unsupported class file major version 65");

    ASMReadException unreadable = ASMReadException.getInstance("cannot open", fromASM);

    Assert.assertEquals("cannot open", unreadable.getMessage());
    Assert.assertSame(fromASM, unreadable.getCause());
  }

  @Test
  public void isAnASMException() {
    Assert.assertTrue(ASMException.class.isAssignableFrom(ASMReadException.class));
  }

  @Test
  public void isNotANotLoadedException() {
    Assert.assertFalse(ASMNotLoadedException.class.isAssignableFrom(ASMReadException.class));
  }
}
