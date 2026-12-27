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

import java.io.ObjectStreamClass;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class ASMNotLoadedExceptionTest {

  @Test
  @SuppressWarnings("ThrowableResultOfMethodCallIgnored")
  public void shouldReturnRightMessage() {
    Assert.assertNull(ASMNotLoadedException.getInstance().getCause());
    String message = ASMNotLoadedException.getInstance().getMessage();
    Assert.assertEquals("ASM 9.x (org.ow2.asm:asm) is required, see https://asm.ow2.io/", message);
  }

  @Test
  public void carriesTheMessageItIsGiven() {
    Assert.assertEquals("refused", ASMNotLoadedException.getInstance("refused").getMessage());
  }

  @Test
  public void carriesTheMessageAndTheCauseItIsGiven() {
    Throwable cause = new NoClassDefFoundError("org/objectweb/asm/ClassReader");

    ASMNotLoadedException refusal = ASMNotLoadedException.getInstance("refused", cause);

    Assert.assertEquals("refused", refusal.getMessage());
    Assert.assertSame(cause, refusal.getCause());
  }

  @Test
  public void isAnASMException() {
    Assert.assertTrue(ASMException.class.isAssignableFrom(ASMNotLoadedException.class));
  }

  @Test
  public void declaresItsSerialVersion() {
    Assert.assertEquals(1L, ObjectStreamClass.lookup(ASMNotLoadedException.class).getSerialVersionUID());
  }
}
