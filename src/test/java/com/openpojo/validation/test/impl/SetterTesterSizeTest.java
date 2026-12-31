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

package com.openpojo.validation.test.impl;

import java.util.AbstractCollection;
import java.util.AbstractList;
import java.util.AbstractMap;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.random.RandomGenerator;
import com.openpojo.validation.ValidatorBuilder;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.junit.Assert.assertEquals;

public class SetterTesterSizeTest {
  @Test
  public void aListWhoseSizeIsUnavailableCanBeReplacedAndTheOtherFieldIsChecked() {
    InitiallyUnloadedList.nameCalls = 0;
    try {
      new SetterTester().run(getPojoClass(InitiallyUnloadedList.class));
      assertEquals(2, InitiallyUnloadedList.nameCalls);
    } finally {
      InitiallyUnloadedList.nameCalls = 0;
    }
  }

  @Test
  public void aMapWhoseSizeIsUnavailableCanBeReplaced() {
    new SetterTester().run(getPojoClass(InitiallyUnloadedMap.class));
  }

  @Test
  public void aSetOnceCollectionCanGainAReadableSizeDuringTheSecondCall() {
    validateSetOnce(CollectionGainsReadableSize.class);
  }

  @Test
  public void aSetOnceCollectionCanLoseAReadableSizeDuringTheSecondCall() {
    validateSetOnce(CollectionLosesReadableSize.class);
  }

  private static void validateSetOnce(Class<?> type) {
    final DeferredSizeGenerator generator = new DeferredSizeGenerator();
    ValidatorBuilder.create().with(new SetterTester()).withRandomGenerator(generator).build()
        .validate(getPojoClass(type));
    assertEquals(2, generator.generated);
  }

  public static class InitiallyUnloadedList {
    private static int nameCalls;
    private List<String> items = new AbstractList<String>() {
      @Override
      public String get(int index) {
        throw new UnsupportedOperationException("list is unloaded");
      }

      @Override
      public int size() {
        throw new UnsupportedOperationException("list is unloaded");
      }
    };
    private String name;

    public void setItems(List<String> items) {
      this.items = items;
    }

    public void setName(String name) {
      this.name = name;
      nameCalls++;
    }
  }

  public static class InitiallyUnloadedMap {
    private Map<String, Integer> counts = new AbstractMap<String, Integer>() {
      @Override
      public Set<Entry<String, Integer>> entrySet() {
        throw new IllegalStateException("map is unloaded");
      }

      @Override
      public int size() {
        throw new IllegalStateException("map is unloaded");
      }
    };

    public void setCounts(Map<String, Integer> counts) {
      this.counts = counts;
    }
  }

  public static class CollectionGainsReadableSize {
    private DeferredSize collection;

    public void setCollection(DeferredSize collection) {
      this.collection = keepFirstWithChangingSize(this.collection, collection, false);
    }
  }

  public static class CollectionLosesReadableSize {
    private DeferredSize collection;

    public void setCollection(DeferredSize collection) {
      this.collection = keepFirstWithChangingSize(this.collection, collection, true);
    }
  }

  private static DeferredSize keepFirstWithChangingSize(DeferredSize held, DeferredSize offered,
                                                        boolean initiallyReadable) {
    if (held == null) {
      offered.sizeReadable = initiallyReadable;
      return offered;
    }
    held.sizeReadable = !initiallyReadable;
    return held;
  }

  public static class DeferredSize extends AbstractCollection<String> {
    private boolean sizeReadable;

    @Override
    public Iterator<String> iterator() {
      return Collections.singleton("item").iterator();
    }

    @Override
    public int size() {
      if (!sizeReadable)
        throw new UnsupportedOperationException("size is unavailable");
      return 1;
    }
  }

  private static class DeferredSizeGenerator implements RandomGenerator {
    private int generated;

    public Collection<Class<?>> getTypes() {
      return Collections.<Class<?>>singletonList(DeferredSize.class);
    }

    public Object doGenerate(Class<?> type) {
      generated++;
      return new DeferredSize();
    }
  }
}
