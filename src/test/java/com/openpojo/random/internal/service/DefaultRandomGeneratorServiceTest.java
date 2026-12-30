/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

import java.lang.reflect.Array;
import java.lang.reflect.Type;
import java.util.AbstractList;
import java.util.AbstractSequentialList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Stack;
import java.util.TreeSet;
import java.util.Vector;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class DefaultRandomGeneratorServiceTest {
  private static final int THREADS = 4;
  private static final int GENERATORS = 1000;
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

  private class DummyRandomGenerator implements RandomGenerator {
    private Class<?>[] types;
    private int counter = 0;

    private void setTypes(final Class<?>[] types) {
      this.types = types;
    }

    public Collection<Class<?>> getTypes() {
      return Arrays.asList(types);
    }

    public Object doGenerate(final Class<?> type) {
      counter++;
      return null;
    }

    private int getCounter() {
      return counter;
    }
  }

  private class ParameterizableDummyRandomGenerator extends DummyRandomGenerator
      implements ParameterizableRandomGenerator {
    public Object doGenerate(final Parameterizable parameterizedType) {
      return null;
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

  @Test
  public void registeredTypesAreThoseAtTheTimeOfTheCall() {
    defaultRandomGeneratorService.registerRandomGenerator(generatorOf(String.class));
    defaultRandomGeneratorService.registerRandomGenerator(generatorOf(Integer.class));
    final Collection<Class<?>> readBefore = defaultRandomGeneratorService.getRegisteredTypes();

    defaultRandomGeneratorService.registerRandomGenerator(generatorOf(Long.class));

    Affirm.affirmEquals("The types read before a registration changed with it",
        new HashSet<Class<?>>(Arrays.<Class<?>>asList(String.class, Integer.class)), new HashSet<Class<?>>(readBefore));
    Affirm.affirmEquals("The types read after the registration",
        new HashSet<Class<?>>(Arrays.<Class<?>>asList(String.class, Integer.class, Long.class)),
        new HashSet<Class<?>>(defaultRandomGeneratorService.getRegisteredTypes()));
  }

  @Test
  public void aGeneratorRegisteredWhileAnotherGivesItsTypesIsKept() {
    final RandomGenerator registeredMeanwhile = generatorOf(Integer.class);
    final RandomGenerator generator = new RandomGenerator() {
      public Collection<Class<?>> getTypes() {
        defaultRandomGeneratorService.registerRandomGenerator(registeredMeanwhile);
        return Collections.<Class<?>>singletonList(String.class);
      }

      public Object doGenerate(final Class<?> type) {
        return null;
      }
    };

    defaultRandomGeneratorService.registerRandomGenerator(generator);

    Affirm.affirmEquals("The generator registered while the other gave its types", registeredMeanwhile,
        defaultRandomGeneratorService.getRandomGeneratorByType(Integer.class));
    Affirm.affirmEquals("The generator that gave its types", generator,
        defaultRandomGeneratorService.getRandomGeneratorByType(String.class));
  }

  @Test
  public void aGeneratorGivesItsTypesOutsideTheRegistrysLock() {
    final AtomicBoolean lockHeld = new AtomicBoolean();

    defaultRandomGeneratorService.registerRandomGenerator(new RandomGenerator() {
      public Collection<Class<?>> getTypes() {
        lockHeld.set(Thread.holdsLock(defaultRandomGeneratorService));
        return Collections.<Class<?>>singletonList(String.class);
      }

      public Object doGenerate(final Class<?> type) {
        return null;
      }
    });

    Affirm.affirmFalse("The registry held its lock while the generator gave its types", lockHeld.get());
  }

  @Test
  public void lookupsOnOtherThreadsAreRightWhileGeneratorsAreRegistered() throws InterruptedException {
    final RandomGenerator defaultGenerator = new DummyRandomGenerator();
    final RandomGenerator generatorOfString = generatorOf(String.class);
    final RandomGenerator generatorOfList = parameterizableGeneratorOf(List.class);
    defaultRandomGeneratorService.setDefaultRandomGenerator(defaultGenerator);
    defaultRandomGeneratorService.registerRandomGenerator(generatorOfString);
    defaultRandomGeneratorService.registerRandomGenerator(generatorOfList);

    final Queue<String> failures = new ConcurrentLinkedQueue<String>();
    final Runnable lookUps = new Runnable() {
      public void run() {
        try {
          final Class<?> typeWithoutAGenerator = DefaultRandomGeneratorServiceTest.class;
          if (defaultRandomGeneratorService.getRandomGeneratorByType(typeWithoutAGenerator) != defaultGenerator)
            failures.add("A type with no generator did not get the default generator");
          if (defaultRandomGeneratorService.getRandomGeneratorByType(String.class) != generatorOfString)
            failures.add("A type with a generator of its own got another");
          if (!new HashSet<Class<?>>(defaultRandomGeneratorService.getRegisteredTypes()).contains(String.class))
            failures.add("The registered types lacked one registered before the threads started");
          if (defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized(List.class))
              != generatorOfList)
            failures.add("A parameterized type with a generator of its own got another");
          if (defaultRandomGeneratorService.getRandomGeneratorByParameterizable(parameterized(typeWithoutAGenerator))
              != defaultGenerator)
            failures.add("A parameterized type with no generator did not get the default generator");
        } catch (Throwable thrown) {
          failures.add(thrown.toString());
        }
      }
    };
    final AtomicBoolean registering = new AtomicBoolean(true);
    final CountDownLatch everyThreadHasLookedUp = new CountDownLatch(THREADS);
    final List<Thread> threads = new ArrayList<Thread>();
    for (int i = 0; i < THREADS; i++) {
      final Thread thread = new Thread(new Runnable() {
        public void run() {
          lookUps.run();
          everyThreadHasLookedUp.countDown();
          while (registering.get())
            lookUps.run();
        }
      });
      threads.add(thread);
      thread.start();
    }

    try {
      everyThreadHasLookedUp.await();
      for (Class<?> type : arrayTypes(GENERATORS))
        defaultRandomGeneratorService.registerRandomGenerator(parameterizableGeneratorOf(type));
    } finally {
      registering.set(false);
    }
    for (Thread thread : threads)
      thread.join();

    Affirm.affirmTrue(failures.size() + " lookups failed while " + GENERATORS + " generators were registered: "
        + new TreeSet<String>(failures), failures.isEmpty());
  }

  @Test
  public void generatorsRegisteredOnSeveralThreadsAtOnceAreAllKept() throws InterruptedException {
    final List<Class<?>> types = arrayTypes(GENERATORS);
    final CountDownLatch start = new CountDownLatch(1);
    final List<Thread> threads = new ArrayList<Thread>();
    for (int i = 0; i < THREADS; i++) {
      final List<Class<?>> share = types.subList(i * GENERATORS / THREADS, (i + 1) * GENERATORS / THREADS);
      final Thread thread = new Thread(new Runnable() {
        public void run() {
          try {
            start.await();
          } catch (InterruptedException interrupted) {
            return;
          }
          for (Class<?> type : share)
            defaultRandomGeneratorService.registerRandomGenerator(generatorOf(type));
        }
      });
      threads.add(thread);
      thread.start();
    }

    start.countDown();
    for (Thread thread : threads)
      thread.join();

    Affirm.affirmEquals("Types registered by " + THREADS + " threads at once", GENERATORS,
        defaultRandomGeneratorService.getRegisteredTypes().size());
  }

  private DummyRandomGenerator generatorOf(final Class<?> type) {
    final DummyRandomGenerator generator = new DummyRandomGenerator();
    generator.setTypes(new Class<?>[] { type });
    return generator;
  }

  private DummyRandomGenerator parameterizableGeneratorOf(final Class<?> type) {
    final DummyRandomGenerator generator = new ParameterizableDummyRandomGenerator();
    generator.setTypes(new Class<?>[] { type });
    return generator;
  }

  private static Parameterizable parameterized(final Class<?> type) {
    return new Parameterizable() {
      public Class<?> getType() {
        return type;
      }

      public boolean isParameterized() {
        return true;
      }

      public List<Type> getParameterTypes() {
        return Collections.<Type>singletonList(String.class);
      }
    };
  }

  /**
   * @return that many different types, at most 1,020: arrays, of arrays, of four classes, and an array has at most
   * 255 dimensions.
   */
  private static List<Class<?>> arrayTypes(final int count) {
    final Class<?>[] elementTypes = { DefaultRandomGeneratorServiceTest.class, DummyRandomGenerator.class,
        String.class, Integer.class };
    final List<Class<?>> types = new ArrayList<Class<?>>();
    for (int i = 0; i < count; i++) {
      elementTypes[i % elementTypes.length] = Array.newInstance(elementTypes[i % elementTypes.length], 0).getClass();
      types.add(elementTypes[i % elementTypes.length]);
    }
    return types;
  }
}
