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

package com.openpojo.reflection.internal.runtime;

import java.time.LocalDate;

import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

public class AccessibilityTest {

  @Before
  public void modulesNeedJava9() {
    Assume.assumeTrue("Modules need Java 9.", JavaRuntime.featureVersion() >= 9);
  }

  @Test
  public void onTheClassPathTheFlagOpensThePackageToEveryUnnamedModule() {
    Assert.assertEquals("--add-opens java.base/java.time=ALL-UNNAMED", Accessibility.addOpensFlag(LocalDate.class));
  }

  @Test
  public void forAReaderInANamedModuleTheFlagOpensThePackageToThatModule() {
    Assert.assertEquals("--add-opens java.base/java.time=java.sql",
        Accessibility.addOpensFlag(LocalDate.class, java.sql.Date.class));
  }
}
