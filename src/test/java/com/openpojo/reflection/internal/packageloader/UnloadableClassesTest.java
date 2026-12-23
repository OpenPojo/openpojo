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

package com.openpojo.reflection.internal.packageloader;

import com.openpojo.reflection.exception.ReflectionException;
import org.junit.Assert;
import org.junit.Test;

/**
 * What a package scan notes about the classes it cannot load, and how it fails with them at its end (#294).
 */
public class UnloadableClassesTest {
  private static final LinkageError NO_MONEY = new NoClassDefFoundError("vendor/Money");
  private static final LinkageError NO_BASE = new NoClassDefFoundError("vendor/Base");

  @Test
  public void aScanThatNotedNothingDoesNotFail() {
    new UnloadableClasses().failIfAny("shop");
  }

  /**
   * A class in a jar on the class path is found twice, through the jar and through the class path.
   */
  @Test
  public void aClassNotedTwiceIsNamedOnceAndTheClassesAreInTheOrderOfTheirNames() {
    UnloadableClasses unloadable = new UnloadableClasses();
    unloadable.add("shop.InvoiceLine", UnloadableClass.failureOf("shop.InvoiceLine", NO_BASE));
    unloadable.add("shop.Invoice$Total", UnloadableClass.failureOf("shop.Invoice$Total", NO_MONEY));
    unloadable.add("shop.Invoice", UnloadableClass.failureOf("shop.Invoice", NO_MONEY));
    unloadable.add("shop.InvoiceLine", UnloadableClass.failureOf("shop.InvoiceLine", NO_BASE));
    try {
      unloadable.failIfAny("shop");
    } catch (ReflectionException expected) {
      Assert.assertEquals("Package [shop] has classes that cannot be loaded:\n"
          + "  Class [shop.Invoice] cannot be loaded: java.lang.NoClassDefFoundError: vendor/Money\n"
          + "  Class [shop.Invoice$Total] cannot be loaded: java.lang.NoClassDefFoundError: vendor/Money\n"
          + "  Class [shop.InvoiceLine] cannot be loaded: java.lang.NoClassDefFoundError: vendor/Base",
          expected.getMessage());
      Assert.assertSame(NO_MONEY, expected.getCause());
      return;
    }
    Assert.fail("Three classes were noted");
  }

  /**
   * The JVM may word why a class cannot be loaded differently the second time it is asked for it.
   */
  @Test
  public void aClassNotedTwiceIsNamedOnceWhateverTheSecondFailureSays() {
    UnloadableClasses unloadable = new UnloadableClasses();
    unloadable.add("shop.Broken", UnloadableClass.failureOf("shop.Broken", NO_BASE));
    unloadable.add("shop.Broken", UnloadableClass.failureOf("shop.Broken", new NoClassDefFoundError("again")));
    try {
      unloadable.failIfAny("shop");
    } catch (ReflectionException expected) {
      Assert.assertEquals("Package [shop] has classes that cannot be loaded:\n"
          + "  Class [shop.Broken] cannot be loaded: java.lang.NoClassDefFoundError: vendor/Base",
          expected.getMessage());
      return;
    }
    Assert.fail("One class was noted");
  }
}
