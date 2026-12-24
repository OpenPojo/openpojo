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

import java.lang.reflect.Field;
import java.time.LocalDate;

import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.endsWith;
import static org.hamcrest.MatcherAssert.assertThat;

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
  public void forAClassInANamedModuleTheFlagOpensThePackageToThatModule() {
    Assert.assertEquals("--add-opens java.base/java.time=java.sql",
        Accessibility.addOpensFlag(LocalDate.class, java.sql.Date.class));
  }

  @Test
  public void onTheClassPathTheFinalFieldMessageAllowsEveryUnnamedModuleToWrite() throws Exception {
    assertThat(Accessibility.finalFieldWriteMessage(finalField()),
        endsWith("start the test JVM with [--enable-final-field-mutation=ALL-UNNAMED]."));
  }

  @Test
  public void forAWriterInANamedModuleTheFinalFieldMessageAllowsThatModuleToWrite() throws Exception {
    assertThat(Accessibility.finalFieldWriteMessage(finalField(), java.sql.Date.class),
        endsWith("start the test JVM with [--enable-final-field-mutation=java.sql]."));
  }

  private static Field finalField() throws NoSuchFieldException {
    return WithAFinalField.class.getDeclaredField("value");
  }

  @SuppressWarnings("unused")
  private static class WithAFinalField {
    private final String value = "initial";
  }
}
