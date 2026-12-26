/*
 * Copyright (c) 2026 Osman Shoukry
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

package com.openpojo.random.collection;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.PriorityBlockingQueue;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.internal.util.Helper;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * A sorted collection compares its elements, so all of them must be generated as one type (#398).
 */
public class SortedCollectionsOfComparableTest {
  private static final int RUNS = 200;

  @Test
  public void theElementsOfASortedCollectionCompareWithEachOther() {
    for (PojoField field : PojoClassFactory.getPojoClass(Sorted.class).getPojoFields()) {
      Set<Class<?>> typesSeen = new HashSet<Class<?>>();
      for (int run = 0; run < RUNS; run++) {
        Collection<?> elements = elementsOf(randomValueOf(field));
        Assert.assertFalse(field.getName(), elements.isEmpty());
        Assert.assertTrue(field.getName() + " mixes " + typesOf(elements), compareWithEachOther(elements));
        typesSeen.addAll(typesOf(elements));
      }
      Assert.assertTrue(field.getName() + " is always filled with " + typesSeen, typesSeen.size() > 1);
    }
  }

  @Test
  public void aCollectionThatDoesNotSortMayMixTypes() {
    for (PojoField field : PojoClassFactory.getPojoClass(Unsorted.class).getPojoFields()) {
      boolean mixed = false;
      for (int run = 0; run < RUNS && !mixed; run++)
        mixed = !compareWithEachOther(elementsOf(randomValueOf(field)));
      Assert.assertTrue(field.getName(), mixed);
    }
  }

  @Test
  public void sortedCollectionsOfComparablePassGetterAndSetterTesters() {
    PojoClass sorted = PojoClassFactory.getPojoClass(TypeVariable.class);
    for (int run = 0; run < RUNS; run++)
      ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build().validate(sorted);
  }

  @Test
  public void aGeneratorGivenToTheValidatorIsUsed() {
    ValidatorBuilder.create().withRandomGenerator(new OnlyVersion())
        .with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(RecordsTypes.class));

    Assert.assertEquals(new HashSet<Class<?>>(Arrays.<Class<?>>asList(Version.class)), RecordsTypes.SEEN);
  }

  @Test
  public void aTypeGeneratedAsItselfIsKept() {
    Assert.assertSame(String.class, Helper.settleOnRegisteredType(String.class));
    Assert.assertSame(Version.class, Helper.settleOnRegisteredType(Version.class));
  }

  private static Object randomValueOf(PojoField field) {
    return RandomFactory.getRandomValue(field);
  }

  private static Collection<?> elementsOf(Object value) {
    return value instanceof Map ? ((Map<?, ?>) value).keySet() : (Collection<?>) value;
  }

  /**
   * Not whether they are of one class: the charsets a JDK has, for one, are each of their own.
   */
  @SuppressWarnings("unchecked")
  private static boolean compareWithEachOther(Collection<?> elements) {
    try {
      for (Object first : elements)
        for (Object second : elements)
          ((Comparable<Object>) first).compareTo(second);
      return true;
    } catch (ClassCastException notOfOneType) {
      return false;
    }
  }

  private static Set<Class<?>> typesOf(Collection<?> elements) {
    Set<Class<?>> types = new HashSet<Class<?>>();
    for (Object element : elements)
      types.add(element.getClass());
    return types;
  }

  @SuppressWarnings({ "unused", "rawtypes" })
  private static class Sorted<T extends Comparable<T>> {
    private SortedSet<Comparable> sortedSet;
    private NavigableSet<Comparable> navigableSet;
    private TreeSet<Comparable> treeSet;
    private ConcurrentSkipListSet<Comparable> concurrentSkipListSet;
    private PriorityQueue<Comparable> priorityQueue;
    private PriorityBlockingQueue<Comparable> priorityBlockingQueue;
    private SortedMap<Comparable, String> sortedMap;
    private NavigableMap<Comparable, String> navigableMap;
    private TreeMap<Comparable, String> treeMap;
    private SortedSet<T> typeVariable;
    private TreeSet<Comparable<String>> parameterized;
  }

  @SuppressWarnings({ "unused", "rawtypes" })
  private static class Unsorted {
    private Set<Comparable> set;
    private List<Comparable> list;
    private Map<Comparable, String> map;
  }

  @SuppressWarnings("unused")
  private static class TypeVariable<T extends Comparable<T>> {
    private SortedSet<T> values;
    private SortedMap<T, String> byKey;

    public SortedSet<T> getValues() {
      return values;
    }

    public void setValues(SortedSet<T> values) {
      this.values = values;
    }

    public SortedMap<T, String> getByKey() {
      return byKey;
    }

    public void setByKey(SortedMap<T, String> byKey) {
      this.byKey = byKey;
    }
  }

  @SuppressWarnings({ "unused", "rawtypes" })
  private static class RecordsTypes {
    private static final Set<Class<?>> SEEN = new HashSet<Class<?>>();
    private SortedSet<Comparable> values;

    public SortedSet<Comparable> getValues() {
      return values;
    }

    public void setValues(SortedSet<Comparable> values) {
      SEEN.addAll(typesOf(values));
      this.values = values;
    }
  }

  private static class Version implements Comparable<Version> {
    private final int number;

    private Version(int number) {
      this.number = number;
    }

    public int compareTo(Version other) {
      return Integer.valueOf(number).compareTo(other.number);
    }
  }

  private static class OnlyVersion implements RandomGenerator {
    public Collection<Class<?>> getTypes() {
      return Arrays.<Class<?>>asList(Version.class);
    }

    public Object doGenerate(Class<?> type) {
      return new Version(RandomFactory.getRandomValue(Integer.class));
    }
  }
}
