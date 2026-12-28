/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.random.internal.service;

import java.util.AbstractList;
import java.util.AbstractSequentialList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Stack;
import java.util.Vector;
import java.util.concurrent.CopyOnWriteArrayList;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.internal.impl.ParameterizableFactory;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class DefaultRandomGeneratorServiceTest {
  private DefaultRandomGeneratorService defaultRandomGeneratorService;

  @Before
  public void setup() {
    defaultRandomGeneratorService = new DefaultRandomGeneratorService();
  }

  @Test
  public void shouldReturnNameBasedOnClassName() {
    Affirm.affirmEquals("Name returned doesn't match class name", DefaultRandomGeneratorService.class.getName(),
        defaultRandomGeneratorService.getName());
  }

  @Test
  public void defaultRandomGeneratorMustNotBeInitialized() {
    Affirm.affirmNull(String.format("defaultRandomGenerator must be initialized to null for [%s]",
        defaultRandomGeneratorService), defaultRandomGeneratorService.getDefaultRandomGenerator());
  }

  @Test
  public void shouldSetAndGetDefaultRandomGenerator() {
    final RandomGenerator randomGenerator = RandomFactory.getRandomValue(RandomGenerator.class);
    defaultRandomGeneratorService.setDefaultRandomGenerator(randomGenerator);

    Affirm.affirmEquals("Setter & Getter must match passed in value", randomGenerator,
        defaultRandomGeneratorService.getDefaultRandomGenerator());
  }

  @Test
  public void shouldGetTypeBasedOnRegisteredRandomGenerator() {
    final Class<?> type = DefaultRandomGeneratorServiceTest.class;

    Affirm.affirmNull("Should not have received a valid random generator for non registered type",
        defaultRandomGeneratorService.getRandomGeneratorByType(type));

    final DummyRandomGenerator dummyRandomGenerator = new DummyRandomGenerator();
    dummyRandomGenerator.setTypes(new Class<?>[] { type });
    defaultRandomGeneratorService.registerRandomGenerator(dummyRandomGenerator);

    Affirm.affirmEquals("Incorrect random generator returned", dummyRandomGenerator,
        defaultRandomGeneratorService.getRandomGeneratorByType(type));

  }

  @Test
  public void shouldGetRandomGeneratorBasedOnAssignability() {
    final Class<?> type = LinkedList.class;

    final DummyRandomGenerator dummyRandomGenerator = new DummyRandomGenerator();
    dummyRandomGenerator.setTypes(new Class<?>[] { type });
    defaultRandomGeneratorService.registerRandomGenerator(dummyRandomGenerator);

    defaultRandomGeneratorService.getRandomGeneratorByType(List.class).doGenerate(List.class);

    Affirm.affirmEquals("Incorrect random generator returned (doGenerate should've incremented call count)", 1,
        dummyRandomGenerator.getCounter());
  }

  @Test
  public void shouldRandomizeWhichRandomGeneratorReturnedBasedOnAssignability() {
    final Class<?> type = LinkedList.class;
    final Class<?> anotherType = ArrayList.class;

    final DummyRandomGenerator dummyRandomGenerator = new DummyRandomGenerator();
    dummyRandomGenerator.setTypes(new Class<?>[] { type });
    defaultRandomGeneratorService.registerRandomGenerator(dummyRandomGenerator);

    final DummyRandomGenerator anotherRandomGenerator = new DummyRandomGenerator();
    anotherRandomGenerator.setTypes(new Class<?>[] { anotherType });
    defaultRandomGeneratorService.registerRandomGenerator(anotherRandomGenerator);

    final List<DummyRandomGenerator> expectedRandomGenerators = new LinkedList<DummyRandomGenerator>();
    expectedRandomGenerators.add(dummyRandomGenerator);
    expectedRandomGenerators.add(anotherRandomGenerator);

    int tolerance = 20;

    while (tolerance > 0 && expectedRandomGenerators.size() > 0) {
      defaultRandomGeneratorService.getRandomGeneratorByType(List.class).doGenerate(List.class);
      for (int index = 0; index < expectedRandomGenerators.size(); index++) {
        final DummyRandomGenerator expectedDummyRandomGenerator = expectedRandomGenerators.get(index);
        if (expectedDummyRandomGenerator.getCounter() > 0) {
          expectedRandomGenerators.remove(expectedDummyRandomGenerator);
        }
      }
      tolerance--;
    }

    Affirm.affirmEquals("Failed to return all possible valid random generators based on assignability", 0,
        expectedRandomGenerators.size());

  }

  @Test
public void plainListGeneratorRegisteredLaterWinsForParameterizedAndRawTypes() throws Exception {
  registerParameterizable(List.class);
  registerParameterizable(ArrayList.class);
  DummyRandomGenerator plain = registerPlain(List.class);

  Assert.assertSame(plain,
      defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized("names")));
  Assert.assertSame(plain, defaultRandomGeneratorService.getRandomGeneratorByParameterizable(raw(List.class)));
}

@Test
public void plainMapGeneratorRegisteredLaterWinsForParameterizedAndRawTypes() throws Exception {
  registerParameterizable(Map.class);
  registerParameterizable(HashMap.class);
  DummyRandomGenerator plain = registerPlain(Map.class);

  Assert.assertSame(plain,
      defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized("scores")));
  Assert.assertSame(plain, defaultRandomGeneratorService.getRandomGeneratorByParameterizable(raw(Map.class)));
}

@Test
public void parameterizableGeneratorRegisteredLaterWinsForParameterizedType() throws Exception {
  DummyRandomGenerator plain = registerPlain(List.class);
  DummyParameterizableRandomGenerator parameterizable = registerParameterizable(List.class);

  Assert.assertSame(parameterizable,
      defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized("names")));
  Assert.assertSame(plain, defaultRandomGeneratorService.getRandomGeneratorByParameterizable(raw(List.class)));
}

@Test
public void assignablePlainGeneratorIsUsedForParameterizedType() throws Exception {
  DummyRandomGenerator plain = registerPlain(ArrayList.class);

  RandomGenerator generator =
      defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized("names"));

  Assert.assertFalse(generator instanceof ParameterizableRandomGenerator);
  Assert.assertTrue(generator instanceof RandomGeneratorAdapter);
  ((RandomGeneratorAdapter) generator).doGenerate(parameterized("names"));
  Assert.assertEquals(1, plain.getCounter());
  Assert.assertEquals(ArrayList.class, plain.getLastType());
}

@Test
public void assignableParameterizableGeneratorBeatsAssignablePlainGenerator() throws Exception {
  DummyRandomGenerator plain = registerPlain(ArrayList.class);
  DummyParameterizableRandomGenerator parameterizable = registerParameterizable(LinkedList.class);

  RandomGenerator generator =
      defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized("names"));

  Assert.assertTrue(generator instanceof ParameterizableRandomGenerator);
  ((ParameterizableRandomGenerator) generator).doGenerate(parameterized("names"));
  Assert.assertEquals(1, parameterizable.getParameterizedCounter());
  Assert.assertEquals(0, plain.getCounter());
}

@Test
public void defaultGeneratorIsUsedWhenNoGeneratorIsRegistered() throws Exception {
  DummyRandomGenerator defaultGenerator = new DummyRandomGenerator();
  defaultRandomGeneratorService.setDefaultRandomGenerator(defaultGenerator);

  Assert.assertSame(defaultGenerator,
      defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized("names")));
}

private DummyRandomGenerator registerPlain(Class<?> type) {
  DummyRandomGenerator generator = new DummyRandomGenerator();
  generator.setTypes(new Class<?>[] {type});
  defaultRandomGeneratorService.registerRandomGenerator(generator);
  return generator;
}

private DummyParameterizableRandomGenerator registerParameterizable(Class<?> type) {
  DummyParameterizableRandomGenerator generator = new DummyParameterizableRandomGenerator();
  generator.setTypes(new Class<?>[] {type});
  defaultRandomGeneratorService.registerRandomGenerator(generator);
  return generator;
}

private Parameterizable parameterized(String fieldName) throws Exception {
  return ParameterizableFactory.getInstance(Holder.class.getDeclaredField(fieldName).getGenericType());
}

private Parameterizable raw(Class<?> type) {
  return ParameterizableFactory.getInstance(type);
}

private static class Holder {
  List<String> names;
  Map<String, Integer> scores;
}

private class DummyRandomGenerator implements RandomGenerator {
    private Class<?>[] types;
    private int counter = 0;
  private Class<?> lastType;

    void setTypes(final Class<?>[] types) {
      this.types = types;
    }

    public Collection<Class<?>> getTypes() {
      return Arrays.asList(types);
    }

    public Object doGenerate(final Class<?> type) {
      counter++;
    lastType = type;
      return null;
    }

    int getCounter() {
      return counter;
}

Class<?> getLastType() {
  return lastType;
}
}

private class DummyParameterizableRandomGenerator extends DummyRandomGenerator
    implements ParameterizableRandomGenerator {
  private int parameterizedCounter;

  @Override
  public Object doGenerate(Parameterizable type) {
    parameterizedCounter++;
    return null;
  }

  int getParameterizedCounter() {
    return parameterizedCounter;
    }
  }

  @Test
  public void picksAmongAssignableGeneratorsInNameOrderFromTheSeededSource() {
    final List<Class<?>> byName = Arrays.<Class<?>>asList(AbstractList.class, AbstractSequentialList.class,
        ArrayList.class, LinkedList.class, Stack.class, Vector.class, CopyOnWriteArrayList.class);
    final List<DummyRandomGenerator> generators = new ArrayList<DummyRandomGenerator>();
    for (Class<?> type : byName) {
      DummyRandomGenerator generator = new DummyRandomGenerator();
      generator.setTypes(new Class<?>[] { type });
      generators.add(generator);
    }
    for (int i = generators.size() - 1; i >= 0; i--)
      defaultRandomGeneratorService.registerRandomGenerator(generators.get(i));

    for (int attempt = 0; attempt < 20; attempt++) {
      RandomSource.reseed("pick " + attempt);
      final DummyRandomGenerator expected = generators.get(RandomSource.getRandom().nextInt(byName.size()));
      final int expectedCount = expected.getCounter() + 1;

      RandomSource.reseed("pick " + attempt);
      defaultRandomGeneratorService.getRandomGeneratorByType(List.class).doGenerate(List.class);

      Affirm.affirmEquals("Attempt " + attempt + " picked another generator", expectedCount, expected.getCounter());
    }
  }
}
