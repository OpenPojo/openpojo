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

package com.openpojo.reflection.internal.bytecode.asm;

import com.openpojo.reflection.internal.version.Version;
import com.openpojo.reflection.java.load.ClassUtil;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * @author oshoukry
 */
public class ASMDetectorTest {
  private ASMDetector asmDetector = ASMDetector.getInstance();

  @Test
  public void canDetectASMLoaded() {
    assertThat(asmDetector.isASMLoaded(), is(true));
  }

  @Test
  public void canDetectASMWhenTheThreadHasNoContextClassLoader() {
    Thread thread = Thread.currentThread();
    ClassLoader original = thread.getContextClassLoader();
    thread.setContextClassLoader(null);
    try {
      assertThat(asmDetector.isASMLoaded(), is(true));
      assertThat(asmDetector.isASM9(), is(true));
      assertThat(asmDetector.getVersion().getVersion(), notNullValue());
    } finally {
      thread.setContextClassLoader(original);
    }
  }

  @Test
  public void canGetBundleVersion() {
    Version currentVersion = asmDetector.getBundleVersion(ClassUtil.loadClass(ASMDetector.ASM_CLASS_NAME));
    assertThat(currentVersion, notNullValue());
    assertThat(currentVersion.getVersion(), notNullValue());
  }

  @Test
  public void canDetectThatTheASMOnTheClasspathIsASM9() {
    assertThat(asmDetector.isASM9(), is(true));
  }

  @Test
  public void opcodesWithASM9AndOnlyAnExperimentalASM10AreASM9() {
    assertThat(ASMDetector.isASM9(ASM9Opcodes.class), is(true));
  }

  @Test
  public void opcodesWithoutASM9AreNotASM9() {
    assertThat(ASMDetector.isASM9(ASM8Opcodes.class), is(false));
  }

  @Test
  public void opcodesWithASM10AreNotASM9() {
    assertThat(ASMDetector.isASM9(ASM10Opcodes.class), is(false));
  }

  @Test
  public void noOpcodesAreNotASM9() {
    assertThat(ASMDetector.isASM9(null), is(false));
  }

  @SuppressWarnings("unused")
  private interface ASM8Opcodes {
    int ASM7 = 7 << 16;
    int ASM8 = 8 << 16;
  }

  @SuppressWarnings("unused")
  private interface ASM9Opcodes {
    int ASM8 = 8 << 16;
    int ASM9 = 9 << 16;
    int ASM10_EXPERIMENTAL = 1 << 24 | 10 << 16;
  }

  @SuppressWarnings("unused")
  private interface ASM10Opcodes {
    int ASM9 = 9 << 16;
    int ASM10 = 10 << 16;
  }

  @Test
  public void shouldNotThrowNullPointerExceptionIfClassIsNotLoaded() {
    Version version = asmDetector.getBundleVersion(null);
    assertThat(version, notNullValue());
  }
}
