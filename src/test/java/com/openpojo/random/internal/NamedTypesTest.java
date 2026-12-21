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

package com.openpojo.random.internal;

import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.LinkedBlockingDeque;

import org.junit.Assert;
import org.junit.Test;

public class NamedTypesTest {
  private static final String LOADED = "java.util.concurrent.LinkedBlockingDeque";
  private static final String MISSING = "com.openpojo.random.internal.NoSuchType";

  @Test
  public void aLoadedTypeIsListed() {
    Assert.assertEquals(Collections.<Class<?>>singletonList(LinkedBlockingDeque.class),
        NamedTypes.ifLoaded(LOADED));
  }

  @Test
  public void aMissingTypeIsLeftOut() {
    Assert.assertTrue(NamedTypes.ifLoaded(MISSING).isEmpty());
  }

  @Test
  public void onlyTheNamedTypeIsListedWhenTheTypeItNeedsIsLoadedToo() {
    Assert.assertEquals(Collections.<Class<?>>singletonList(LinkedBlockingDeque.class),
        NamedTypes.ifLoaded(LOADED, "java.util.ArrayDeque"));
  }

  @Test
  public void aLoadedTypeIsLeftOutWhenTheTypeItNeedsIsMissing() {
    Assert.assertTrue(NamedTypes.ifLoaded(LOADED, MISSING).isEmpty());
  }

  @Test
  public void aCollectionIsMadeWithTheNoArgumentConstructor() {
    Collection<?> collection = NamedTypes.newCollection(LOADED);

    Assert.assertEquals(LinkedBlockingDeque.class, collection.getClass());
    Assert.assertTrue(collection.isEmpty());
    Assert.assertEquals(Integer.MAX_VALUE, ((LinkedBlockingDeque<?>) collection).remainingCapacity());
  }

  @Test
  public void aCollectionIsMadeWithTheArgumentsGiven() {
    Collection<?> collection = NamedTypes.newCollection(LOADED, 7);

    Assert.assertEquals(7, ((LinkedBlockingDeque<?>) collection).remainingCapacity());
  }
}
