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

package com.openpojo.random.collection;

import java.io.Serializable;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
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

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.random.internal.util.Helper;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.impl.ParameterizableFactory;
import com.openpojo.registry.ServiceRegistrar;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * A sorted collection compares its elements, so all of them must be generated as one type (#398).
 */
public class SortedCollectionsOfComparableTest {
  private static final int RUNS = 200;
  private static final int SEEDS = 20;

  @Test
  public void theElementsOfASortedCollectionCompareWithEachOther() {
    for (PojoField field : PojoClassFactory.getPojoClass(Sorted.class).getPojoFields())
      assertEachRunFillsWithOneType(field);
  }

  /**
   * An element type that isn't Comparable, such as Object or Serializable, is filled with a type that is both.
   */
  @Test
  public void aSortedCollectionOfAWiderTypeIsFilledWithAComparableTypeOfIt() {
    for (PojoField field : PojoClassFactory.getPojoClass(Wider.class).getPojoFields())
      assertEachRunFillsWithOneType(field);
  }

  private static void assertEachRunFillsWithOneType(PojoField field) {
    Class<?> elementType = ParameterizableFactory.getInstance(field.getParameterTypes().get(0)).getType();
    Set<Class<?>> typesSeen = new HashSet<Class<?>>();
    for (int run = 0; run < RUNS; run++) {
      Collection<?> elements = elementsOf(randomValueOf(field));
      Assert.assertFalse(field.getName(), elements.isEmpty());
      Assert.assertTrue(field.getName() + " mixes " + typesOf(elements), compareWithEachOther(elements));
      for (Object element : elements)
        Assert.assertTrue(field.getName() + " holds a " + element.getClass(), elementType.isInstance(element));
      typesSeen.addAll(typesOf(elements));
    }
    Assert.assertTrue(field.getName() + " is always filled with " + typesSeen, typesSeen.size() > 1);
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
    RecordsTypes.SEEN.clear();
    ValidatorBuilder.create().withRandomGenerator(new OnlyVersion())
        .with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(RecordsTypes.class));

    Assert.assertEquals(new HashSet<Class<?>>(Arrays.<Class<?>>asList(Version.class)), RecordsTypes.SEEN);
  }

  @Test
  public void aGeneratorGivenToTheValidatorIsUsedForAWiderType() {
    for (int run = 0; run < RUNS; run++) {
      ValidatorBuilder withVersions = ValidatorBuilder.create().withRandomGenerator(new OnlyVersion());
      for (List<Object> elements : elementsOfEachField(withVersions, WiderThanVersion.class))
        Assert.assertEquals(Collections.<Class<?>>singleton(Version.class), typesOf(elements));
    }
  }

  /**
   * Not in the order of the registry, which another JVM gives its types in another order.
   */
  @Test
  public void aWiderTypeIsPickedByNameFromTheSeededSource() {
    List<Class<?>> byName = new ArrayList<Class<?>>();
    for (Class<?> type : ServiceRegistrar.getInstance().getRandomGeneratorService().getRegisteredTypes())
      if (Comparable.class.isAssignableFrom(type))
        byName.add(type);
    Collections.sort(byName, new Comparator<Class<?>>() {
      public int compare(Class<?> first, Class<?> second) {
        return first.getName().compareTo(second.getName());
      }
    });

    for (int attempt = 0; attempt < SEEDS; attempt++) {
      RandomSource.reseed("pick " + attempt);
      Class<?> expected = byName.get(RandomSource.getRandom().nextInt(byName.size()));

      RandomSource.reseed("pick " + attempt);
      Assert.assertSame("attempt " + attempt, expected, Helper.settleOnRegisteredType(Object.class));
    }
  }

  @Test
  public void aTypeGeneratedAsItselfIsKept() {
    Assert.assertSame(String.class, Helper.settleOnRegisteredType(String.class));
    Assert.assertSame(Version.class, Helper.settleOnRegisteredType(Version.class));
    Assert.assertSame(Unsorted.class, Helper.settleOnRegisteredType(Unsorted.class));
  }

  @Test
  public void aParameterizedElementTypeKeepsItsTypeArguments() {
    OnlyBoxes boxes = new OnlyBoxes();

    elementsOfEachField(ValidatorBuilder.create().withRandomGenerator(boxes), Shapes.class);

    Assert.assertEquals(Collections.singleton(Arrays.<Type>asList(String.class)), boxes.typeArgumentsSeen);
  }

  /**
   * A generator added for a collection that sorts is filled here too, without a field of its own in this test.
   */
  @Test
  public void everyRegisteredCollectionAndMapIsFilledWithComparables() {
    Set<Class<?>> filled = new HashSet<Class<?>>();
    for (Class<?> type : ServiceRegistrar.getInstance().getRandomGeneratorService().getRegisteredTypes()) {
      if (!takesAnyElement(type))
        continue;
      Parameterizable ofComparables = ofComparables(type);
      for (int run = 0; run < RUNS; run++) {
        try {
          RandomFactory.getRandomValue(ofComparables);
        } catch (ClassCastException mixed) {
          throw new AssertionError(type.getName() + " compares its elements, and got more than one type", mixed);
        }
      }
      filled.add(type);
    }

    for (PojoField field : PojoClassFactory.getPojoClass(Sorted.class).getPojoFields())
      Assert.assertTrue(field.getName(), filled.contains(field.getType()));
  }

  @Test
  public void aSeedRepeatsTheElementsOfASortedCollection() {
    for (long seed = 1; seed <= SEEDS; seed++) {
      Assert.assertEquals("seed " + seed, elementsWithSeed(seed, Sorted.class), elementsWithSeed(seed, Sorted.class));
      Assert.assertEquals("seed " + seed, elementsWithSeed(seed, Wider.class), elementsWithSeed(seed, Wider.class));
    }
  }

  private static List<List<Object>> elementsWithSeed(long seed, Class<?> type) {
    return elementsOfEachField(ValidatorBuilder.create().withSeed(seed), type);
  }

  /**
   * The elements, in the order the collection gives them, of each field of the type in that validator.
   */
  private static List<List<Object>> elementsOfEachField(ValidatorBuilder validator, Class<?> type) {
    final List<List<Object>> elements = new ArrayList<List<Object>>();
    validator.with(new Tester() {
      public void run(PojoClass pojoClass) {
        for (PojoField field : pojoClass.getPojoFields())
          elements.add(new ArrayList<Object>(elementsOf(randomValueOf(field))));
      }
    }).build().validate(PojoClassFactory.getPojoClass(type));
    return elements;
  }

  /**
   * Not an EnumSet, a DelayQueue or a list of JMX attributes, whose elements have to be of a type of their own.
   */
  private static boolean takesAnyElement(Class<?> type) {
    if (!Collection.class.isAssignableFrom(type) && !Map.class.isAssignableFrom(type))
      return false;
    return type.getTypeParameters().length > 0 && type.getTypeParameters()[0].getBounds()[0] == Object.class;
  }

  /**
   * @return the type with Comparable as its element or key type, and String as a map's value type.
   */
  private static Parameterizable ofComparables(final Class<?> type) {
    final List<Type> parameters = new ArrayList<Type>();
    parameters.add(Comparable.class);
    while (parameters.size() < type.getTypeParameters().length)
      parameters.add(String.class);

    return new Parameterizable() {
      public Class<?> getType() {
        return type;
      }

      public boolean isParameterized() {
        return true;
      }

      public List<Type> getParameterTypes() {
        return parameters;
      }
    };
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

  @SuppressWarnings("unused")
  private static class Wider<T, S extends Serializable & Comparable<S>> {
    private SortedSet<T> unbounded;
    private TreeSet<?> wildcard;
    private PriorityQueue<Object> objects;
    private SortedSet<S> serializableFirst;
    private TreeMap<Serializable, String> serializableKeys;
  }

  @SuppressWarnings("unused")
  private static class WiderThanVersion {
    private SortedSet<Serializable> values;
    private TreeMap<Serializable, String> byKey;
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

  private static class Version implements Comparable<Version>, Serializable {
    private final int number;

    private Version(int number) {
      this.number = number;
    }

    public int compareTo(Version other) {
      return Integer.valueOf(number).compareTo(other.number);
    }
  }

  private interface Shape<T> extends Comparable<Shape<T>> {
  }

  private static class Box<T> implements Shape<T> {
    public int compareTo(Shape<T> other) {
      return 0;
    }
  }

  @SuppressWarnings("unused")
  private static class Shapes {
    private SortedSet<Shape<String>> values;
  }

  private static class OnlyBoxes implements ParameterizableRandomGenerator {
    private final Set<List<Type>> typeArgumentsSeen = new HashSet<List<Type>>();

    public Collection<Class<?>> getTypes() {
      return Arrays.<Class<?>>asList(Box.class);
    }

    public Object doGenerate(Class<?> type) {
      typeArgumentsSeen.add(Collections.<Type>emptyList());
      return new Box<Object>();
    }

    public Object doGenerate(Parameterizable parameterizedType) {
      typeArgumentsSeen.add(parameterizedType.getParameterTypes());
      return new Box<Object>();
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
