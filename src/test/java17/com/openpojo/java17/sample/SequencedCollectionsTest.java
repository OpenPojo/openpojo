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

package com.openpojo.java17.sample;

import java.lang.reflect.Proxy;

import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.java.load.ClassUtil;

/**
 * JDK 21 added SequencedCollection, SequencedSet and SequencedMap.
 */
public class SequencedCollectionsTest {

  @Test
  public void generatesEverySequencedType() {
    for (String name : new String[] { "java.util.SequencedCollection", "java.util.SequencedSet", "java.util.SequencedMap" }) {
      Class<?> type = ClassUtil.loadClass(name);
      Assume.assumeTrue("Needs JDK 21+", type != null);
      Object value = RandomFactory.getRandomValue(type);
      Assert.assertNotNull(name, value);
      Assert.assertTrue(name + " got " + value.getClass(), type.isInstance(value));
      Assert.assertFalse(name + " fell back to a proxy", Proxy.isProxyClass(value.getClass()));
    }
  }
}
