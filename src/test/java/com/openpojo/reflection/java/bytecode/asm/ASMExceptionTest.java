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

import java.lang.reflect.Modifier;

import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.java.bytecode.asm.ASMException.asmNotLoadedException;
import static com.openpojo.reflection.java.bytecode.asm.ASMException.asmReadException;

public class ASMExceptionTest {

  @Test
  public void isAbstractSoOnlyItsChildrenAreThrown() {
    Assert.assertTrue(Modifier.isAbstract(ASMException.class.getModifiers()));
  }

  @Test
  public void makesANotLoadedExceptionWithItsMessage() {
    ASMNotLoadedException refusal = asmNotLoadedException("no ASM");

    Assert.assertEquals("no ASM", refusal.getMessage());
    Assert.assertNull(refusal.getCause());
  }

  @Test
  public void makesANotLoadedExceptionWithItsMessageAndItsCause() {
    Throwable cause = new NoClassDefFoundError("org/objectweb/asm/ClassReader");

    ASMNotLoadedException refusal = asmNotLoadedException("cannot link to ASM", cause);

    Assert.assertEquals("cannot link to ASM", refusal.getMessage());
    Assert.assertSame(cause, refusal.getCause());
  }

  @Test
  public void makesAReadExceptionWithItsMessageAndWhatASMThrew() {
    Throwable fromASM = new IllegalArgumentException("Unsupported class file major version 65");

    ASMReadException unreadable = asmReadException("cannot open", fromASM);

    Assert.assertEquals("cannot open", unreadable.getMessage());
    Assert.assertSame(fromASM, unreadable.getCause());
  }

  @Test
  public void isARuntimeException() {
    Assert.assertTrue(RuntimeException.class.isAssignableFrom(ASMException.class));
  }

  @Test
  public void findInReturnsTheFailureItself() {
    ASMException failure = asmNotLoadedException("ASM failed");
    Assert.assertSame(failure, ASMException.findIn(failure));
  }

  @Test
  public void findInFindsANotLoadedException() {
    ASMNotLoadedException refusal = asmNotLoadedException("refused");
    Assert.assertSame(refusal, ASMException.findIn(new IllegalStateException("outer", refusal)));
  }

  @Test
  public void findInFindsAReadException() {
    ASMReadException unreadable = asmReadException("unreadable", null);
    Assert.assertSame(unreadable, ASMException.findIn(new IllegalStateException("outer", unreadable)));
  }

  @Test
  public void findInLooksThroughWrappingExceptions() {
    ASMException failure = asmReadException("ASM failed", null);
    RuntimeException wrapped = new IllegalStateException("outer", new RuntimeException("middle", failure));
    Assert.assertSame(failure, ASMException.findIn(wrapped));
  }

  @Test
  public void findInReturnsTheOutermost() {
    ASMException inner = asmNotLoadedException("inner");
    ASMException outer = asmReadException("outer", inner);
    Assert.assertSame(outer, ASMException.findIn(new IllegalStateException("wrapper", outer)));
  }

  @Test
  public void findInReturnsNullWhenNoCauseIsAnASMException() {
    Assert.assertNull(ASMException.findIn(new IllegalStateException("outer", new RuntimeException("inner"))));
  }

  @Test
  public void findInReturnsNullForNoFailure() {
    Assert.assertNull(ASMException.findIn(null));
  }

  @Test(timeout = 5000)
  public void findInStopsOnACyclicCauseChain() {
    RuntimeException first = new RuntimeException("first");
    RuntimeException second = new RuntimeException("second", first);
    first.initCause(second);
    Assert.assertNull(ASMException.findIn(second));
  }
}
