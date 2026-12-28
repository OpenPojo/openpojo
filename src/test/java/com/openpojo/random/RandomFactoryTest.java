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

package com.openpojo.random;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.openpojo.random.loop.Employee;
import com.openpojo.random.loop.RandomEmployee;
import com.openpojo.random.sampleclasses.AClassWithBusinessKey;
import com.openpojo.random.sampleclasses.AClassWithNoRegisteredRandomGenerator;
import com.openpojo.random.sampleclasses.NoRandomGeneratorPerson;
import com.openpojo.random.sampleclasses.hierarchy.ClassExtendingClassImplementingSomeInterface;
import com.openpojo.random.sampleclasses.hierarchy.ClassImplementingSomeInterface;
import com.openpojo.random.sampleclasses.hierarchy.SomeInterface;
import com.openpojo.random.sampleclasses.hierarchy.SomeInterfaceRandomGenerator;
import com.openpojo.registry.ServiceRegistrar;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.Matchers.notNullValue;

/**
 * @author oshoukry
 */
public class RandomFactoryTest {
  private final String randomString = RandomFactory.getRandomValue(String.class);

  /**
   * Test method for {@link com.openpojo.random.RandomFactory#addRandomGenerator(com.openpojo.random.RandomGenerator)}
   * .
   */
  @Test
public void plainListAndMapGeneratorsAreUsedForParameterizedAndRawFields() {
  CountingGenerator listGenerator = new CountingGenerator(List.class);
  CountingGenerator mapGenerator = new CountingGenerator(Map.class);
  try {
    RandomFactory.addRandomGenerator(listGenerator);
    RandomFactory.addRandomGenerator(mapGenerator);
    Holder holder = RandomFactory.getRandomValue(Holder.class);
    Assert.assertEquals(2, listGenerator.counter);
    Assert.assertEquals(2, mapGenerator.counter);
    Assert.assertTrue(holder.names instanceof LinkedList);
    Assert.assertTrue(holder.everything instanceof LinkedList);
    Assert.assertTrue(holder.scores instanceof TreeMap);
    Assert.assertTrue(holder.everythingMap instanceof TreeMap);
  } finally {
    ServiceRegistrar.getInstance().initializeRandomGeneratorService();
  }
}

public static class Holder {
  public List<String> names;
  public List everything;
  public Map<String, Integer> scores;
  public Map everythingMap;
}

private static class CountingGenerator implements RandomGenerator {
  private final Class<?> type;
  private int counter;
  CountingGenerator(Class<?> type) {
    this.type = type;
  }
  @Override
  public Collection<Class<?>> getTypes() {
    return Arrays.asList(new Class<?>[] {type});
  }
  @Override
  public Object doGenerate(Class<?> type) {
    counter++;
    return type == List.class ? new LinkedList<>() : new TreeMap<>();
  }
}

@Test
public void testAddRandomGenerator() {
    RandomFactory.addRandomGenerator(new RandomGenerator() {

      public Object doGenerate(final Class<?> type) {
        return new RegisteredDummy(randomString);
      }

      public Collection<Class<?>> getTypes() {
        return Arrays.asList(new Class<?>[] { RegisteredDummy.class });
      }

    });

    Assert.assertEquals("RandomGenerator registration failed", randomString,
        RandomFactory.getRandomValue(RegisteredDummy.class).getValue());
  }

  /**
   * Test that the RandomFactory detects and breaks cyclic dependencies.
   */
  @Test
  public void testRandomLoop() {
    RandomFactory.addRandomGenerator(new RandomEmployee());
    Assert.assertNotNull(RandomFactory.getRandomValue(Employee.class));
    Assert.assertNotNull(RandomFactory.getRandomValue(Employee.class));
  }

  @Test
  public void shouldDetectCyclicLoopForNonRegisteredRandomGenerator() {
    RandomFactory.getRandomValue(NoRandomGeneratorPerson.class);
  }

  @Test
  public void shouldGenerateAbstract() {
    com.openpojo.random.sampleclasses.AnAbstractClass anAbstractClass =
        RandomFactory.getRandomValue(com.openpojo.random.sampleclasses.AnAbstractClass.class);
    Assert.assertNotNull(anAbstractClass);
  }

  @Test
  public void generateRandomWithNoRegisteredRandomGenerator() {
    final Class<?> clazz = AClassWithNoRegisteredRandomGenerator.class;

    final Object someInstance = RandomFactory.getRandomValue(clazz);

    Affirm.affirmNotNull(String.format("Null value returned for random instance of [%s]", clazz.getName()), someInstance);

    Affirm.affirmFalse(String.format("Non randomized instance returned (i.e. same object) for [%s]", clazz.getName()),
        someInstance.equals(RandomFactory.getRandomValue(clazz)));
  }

  @Test
  public void shouldRegisterHierarchyOfTypes() {
    RandomFactory.addRandomGenerator(SomeInterfaceRandomGenerator.getInstance());
    final Class<?> someInterface = SomeInterface.class;
    final Class<?> classImplementingSomeInterface = ClassImplementingSomeInterface.class;
    final Class<?> classExtendingClassImplmentingSomeInterface = ClassExtendingClassImplementingSomeInterface.class;
    Object instance = RandomFactory.getRandomValue(someInterface);

    Affirm.affirmNotNull(String.format("RandomFactory failed to retrieve random instance for interface [%s]", someInterface),
        instance);

    Affirm.affirmEquals("RandomFactory failed to lookup proper random generator from heirarchy",
        classExtendingClassImplmentingSomeInterface, instance.getClass());

    instance = RandomFactory.getRandomValue(classImplementingSomeInterface);

    Affirm.affirmEquals("RandomFactory failed to lookup proper random generator from heirarchy",
        classExtendingClassImplmentingSomeInterface, instance.getClass());
  }

  @Test
  public void shouldPopulateFieldsWithBusinessKeys() {
    AClassWithBusinessKey classWithBusinessKey = RandomFactory.getRandomValue(AClassWithBusinessKey.class);
    Assert.assertThat(classWithBusinessKey.getSomeKey(), notNullValue());
  }


  private class RegisteredDummy {
    private final String value;

    RegisteredDummy(final String value) {
      this.value = value;
    }

    String getValue() {
      return value;
    }
  }
}
