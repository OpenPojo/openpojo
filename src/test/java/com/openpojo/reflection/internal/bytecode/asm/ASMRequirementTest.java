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

package com.openpojo.reflection.internal.bytecode.asm;

import com.openpojo.reflection.internal.version.VersionFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

public class ASMRequirementTest {

  private static final String CANNOT = "Cannot: ";
  private static final String OR_ELSE = "";

  @Test
  public void acceptsASM9WhenManifestCarriesAnOSGiBuildStamp() {
    ASMRequirement.require(CANNOT, OR_ELSE, true,
        VersionFactory.getVersion("9.4.0.v20230326-1242"), true);
  }

  @Test
  public void acceptsASM9WhenManifestNamesAnotherVersion() {
    ASMRequirement.require(CANNOT, OR_ELSE, true, VersionFactory.getVersion("2.3.1"), true);
  }

  @Test
  public void acceptsNormalASM9Versions() {
    for (String version : new String[] { "9.0", "9.11.1" }) {
      ASMRequirement.require(CANNOT, OR_ELSE, true, VersionFactory.getVersion(version), true);
    }
  }

  @Test
  public void refusesASM8NamingTheManifestVersion() {
    ASMNotLoadedException refused = refuse(true, "8.0.1", false);
    assertThat(refused.getMessage(), containsString("found [8.0.1]"));
    assertThat(refused.getMessage(), containsString("org.ow2.asm:asm 9.0 or later, before 10"));
  }

  @Test
  public void refusesASM10NamingTheManifestVersion() {
    ASMNotLoadedException refused = refuse(true, "10.0", false);
    assertThat(refused.getMessage(), containsString("found [10.0]"));
    assertThat(refused.getMessage(), containsString("org.ow2.asm:asm 9.0 or later, before 10"));
  }

  private ASMNotLoadedException refuse(boolean loaded, String version, boolean asmIsASM9) {
    try {
      ASMRequirement.require(CANNOT, OR_ELSE, loaded, VersionFactory.getVersion(version), asmIsASM9);
    } catch (ASMNotLoadedException refused) {
      return refused;
    }
    throw new AssertionError("ASM should have been refused");
  }
}