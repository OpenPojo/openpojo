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

package com.openpojo.reflection;

import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

/**
 * The isRecord() and isSealed() defaults on every JDK, Java 8 included: a plain class is neither.
 * src/test/java17 covers records and sealed types on JDK 17+.
 */
public class PojoClassDefaultsTest {

  @Test
  public void aPlainClassIsNotARecord() {
    Assert.assertFalse(PojoClassFactory.getPojoClass(String.class).isRecord());
    Assert.assertFalse(PojoClassFactory.getPojoClass(PojoClassDefaultsTest.class).isRecord());
  }

  @Test
  public void aPlainClassIsNotSealed() {
    Assert.assertFalse(PojoClassFactory.getPojoClass(String.class).isSealed());
    Assert.assertFalse(PojoClassFactory.getPojoClass(PojoClassDefaultsTest.class).isSealed());
  }
}
