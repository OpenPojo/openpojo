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

import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.test.Tester;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author Beehtrix
 */
public class BoundedTypeVariablesTesterTest {

  public static class Plain<T> {
    private List<T> items;

    public List<T> getItems() {
      return items;
    }

    public void setItems(List<T> items) {
      this.items = items;
    }
  }

  public static class Range<T extends Comparable<T>> {
    private Set<T> values;

    public Set<T> getValues() {
      return values;
    }

    public void setValues(Set<T> values) {
      this.values = values;
    }
  }

  public static class Tags<E extends Enum<E>> {
    private EnumSet<E> tags;

    public EnumSet<E> getTags() {
      return tags;
    }

    public void setTags(EnumSet<E> tags) {
      this.tags = tags;
    }
  }

  public static class EnumMapHolder<K extends Enum<K>> {
    private EnumMap<K, String> entries;

    public EnumMap<K, String> getEntries() {
      return entries;
    }

    public void setEntries(EnumMap<K, String> entries) {
      this.entries = entries;
    }
  }

  public static class Grid<T> {
    private List<T[]> rows;

    public List<T[]> getRows() {
      return rows;
    }

    public void setRows(List<T[]> rows) {
      this.rows = rows;
    }
  }

  public static class Index {
    private Map<String, ? extends Collection<String>> index;

    public Map<String, ? extends Collection<String>> getIndex() {
      return index;
    }

    public void setIndex(Map<String, ? extends Collection<String>> index) {
      this.index = index;
    }
  }

  public static class Holder<T extends Comparable<T>> {
    private final T value;

    public Holder(T value) {
      this.value = value;
    }

    public T getValue() {
      return value;
    }
  }

  public static class Bag<T> {
    private final T[] items;

    @SafeVarargs
    public Bag(T... items) {
      this.items = items;
    }

    public T[] getItems() {
      return items;
    }
  }

  public static class BrokenGetter<T extends Comparable<T>> {
    private Set<T> values;

    public Set<T> getValues() {
      return null;
    }

    public void setValues(Set<T> values) {
      this.values = values;
    }
  }

  public static class BrokenSetter<T extends Comparable<T>> {
    private Set<T> values;

    public Set<T> getValues() {
      return values;
    }

    public void setValues(Set<T> values) {
    }
  }

  @Test
  public void gettersAndSettersPassOnBoundedTypeVariablesWildcardsAndGenericArrays() {
    for (Class<?> type : new Class<?>[] { Plain.class, Range.class, Tags.class, EnumMapHolder.class, Grid.class,
        Index.class }) {
      run(new GetterTester(), type);
      run(new SetterTester(), type);
    }
  }

  @Test
  public void getterPassesOnConstructorsWithBoundedTypeVariableAndGenericArrayParameters() {
    run(new GetterTester(), Holder.class);
    run(new GetterTester(), Bag.class);
  }

  @Test
  public void brokenGetterOnABoundedGenericFieldStillFails() {
    AssertionError failure = null;
    try {
      run(new GetterTester(), BrokenGetter.class);
    } catch (AssertionError expected) {
      failure = expected;
    }
    Assert.assertNotNull("Expected the broken getter to fail", failure);
    Assert.assertTrue(failure.getMessage(), failure.getMessage().contains("BrokenGetter"));
  }

  @Test
  public void brokenSetterOnABoundedGenericFieldStillFails() {
    AssertionError failure = null;
    try {
      run(new SetterTester(), BrokenSetter.class);
    } catch (AssertionError expected) {
      failure = expected;
    }
    Assert.assertNotNull("Expected the broken setter to fail", failure);
    Assert.assertTrue(failure.getMessage(), failure.getMessage().contains("BrokenSetter"));
  }

  private static void run(Tester tester, Class<?> type) {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(type);
    tester.run(pojoClass);
  }
}
