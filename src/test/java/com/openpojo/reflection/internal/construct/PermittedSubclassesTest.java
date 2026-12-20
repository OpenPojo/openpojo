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

package com.openpojo.reflection.internal.construct;

import java.io.Serializable;
import java.util.AbstractList;

import com.openpojo.reflection.internal.runtime.JavaTypes;
import org.junit.Assert;
import org.junit.Test;

/**
 * On every JDK, Java 8 included, a type that is not sealed has no permitted subclasses and is made as before.
 * src/test/java17 covers sealed types (#196).
 */
public class PermittedSubclassesTest {

  @Test
  public void aTypeThatIsNotSealedNeedsNoPermittedSubclass() {
    Assert.assertFalse(PermittedSubclasses.areNeededFor(null));
    Assert.assertFalse(PermittedSubclasses.areNeededFor(String.class));
    Assert.assertFalse(PermittedSubclasses.areNeededFor(Serializable.class));
    Assert.assertFalse(PermittedSubclasses.areNeededFor(AbstractList.class));
  }

  @Test
  public void aTypeThatIsNotSealedPermitsNoSubclass() {
    Assert.assertTrue(JavaTypes.getPermittedSubclasses(null).isEmpty());
    Assert.assertTrue(JavaTypes.getPermittedSubclasses(Serializable.class).isEmpty());
  }
}
