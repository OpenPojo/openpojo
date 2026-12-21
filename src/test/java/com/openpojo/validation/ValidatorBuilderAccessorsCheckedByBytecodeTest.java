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

package com.openpojo.validation;

import com.openpojo.reflection.internal.version.VersionFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.validation.test.impl.GetterTester;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

public class ValidatorBuilderAccessorsCheckedByBytecodeTest {

  @Test
  public void buildsWithTheBytecodeCheckWhenASMIsOnTheClasspath() {
    Assert.assertNotNull(ValidatorBuilder.create().withAccessorsCheckedByBytecode().with(new GetterTester()).build());
  }

  @Test
  public void theBytecodeCheckFailsTheBuildWithAnASMOlderThan9NamingTheVersionFound() {
    boolean asmLoaded = true;
    try {
      ValidatorBuilder.requireASM(asmLoaded, VersionFactory.getVersion("7.3.1"), false);
    } catch (ASMNotLoadedException expected) {
      assertThat(expected.getMessage(), containsString("found [7.3.1] of ASM"));
      assertThat(expected.getMessage(), containsString("Replace it with org.ow2.asm:asm 9.0 or later, before 10"));
      assertThat(expected.getMessage(), not(containsString("not on the classpath")));
      return;
    }
    Assert.fail("The bytecode check with ASM 7 did not fail");
  }

  /**
   * The same ASM versions as for a generated subclass: ASM 10 is refused though it has the ASM 9 API.
   */
  @Test
  public void theBytecodeCheckFailsTheBuildWithASM10() {
    boolean asmLoaded = true;
    boolean asm9Api = true;
    try {
      ValidatorBuilder.requireASM(asmLoaded, VersionFactory.getVersion("10.0"), asm9Api);
    } catch (ASMNotLoadedException expected) {
      assertThat(expected.getMessage(), containsString("found [10.0] of ASM"));
      return;
    }
    Assert.fail("The bytecode check with ASM 10 did not fail");
  }

  @Test
  public void theBytecodeCheckFailsTheBuildWithoutASM() {
    boolean asmLoaded = false;
    try {
      ValidatorBuilder.requireASM(asmLoaded, VersionFactory.getVersion(null), false);
    } catch (ASMNotLoadedException expected) {
      assertThat(expected.getMessage(), containsString("withAccessorsCheckedByBytecode()"));
      assertThat(expected.getMessage(), containsString("ASM is not on the classpath. Add org.ow2.asm:asm 9.0 or later,"
          + " before 10"));
      return;
    }
    Assert.fail("The bytecode check without ASM did not fail");
  }
}
