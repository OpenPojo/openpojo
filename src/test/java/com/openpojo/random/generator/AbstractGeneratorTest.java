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

package com.openpojo.random.generator;

import java.util.Collection;
import java.util.List;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.java.load.ClassUtil;
import com.openpojo.utils.jdk.JdkEncapsulation;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public abstract class AbstractGeneratorTest {

  protected abstract PojoClass getPojoClass();

  protected abstract String getTypeName();

  protected abstract RandomGenerator getRandomGenerator();

  /**
   * Override for a type in a package the JDK may refuse to open (JDK 16+).
   *
   * @return the start of the --add-opens flag a refusal must name, or null when the type is always reachable.
   */
  protected String getAddOpensFlag() {
    return null;
  }

  private boolean expectRefusal() {
    return getAddOpensFlag() != null && !JdkEncapsulation.isOpen(ClassUtil.loadClass(getTypeName()));
  }

  @Before
  public void before() {
    Assume.assumeTrue(getTypeName() != null);
  }

  @Test
  public void singlePrivateConstructor() {
    List<PojoMethod> constructors = getPojoClass().getPojoConstructors();
    Assert.assertEquals("Should have only one constructor", 1, constructors.size());
    Assert.assertTrue("Constructor should be private", constructors.get(0).isPrivate());
  }

  @Test
  public void canConstruct() {
    Assert.assertNotNull("Should be able to construct", getRandomGenerator());
  }

  private void assumeClassIsLoaded() {
    Assume.assumeTrue(ClassUtil.isClassLoaded(getTypeName()));
  }

  @Test
  public void whenGetTypesShouldReturnExpectedType() {
    assumeClassIsLoaded();

    Collection<Class<?>> types = getRandomGenerator().getTypes();
    Assert.assertEquals("Should only declare one type", 1, types.size());
    Assert.assertEquals(getTypeName(), types.iterator().next().getName());
  }

  @Test
  public void whenDoGenerateReturnsDifferentInstances() {
    assumeClassIsLoaded();
    if (expectRefusal()) {
      JdkEncapsulation.assertRefusedNaming(getAddOpensFlag(), new Runnable() {
        public void run() {
          getRandomGenerator().doGenerate(null);
        }
      });
      return;
    }

    Object first = getRandomGenerator().doGenerate(null);
    Assert.assertNotNull("First should not be null", first);

    Object second = getRandomGenerator().doGenerate(null);
    Assert.assertNotNull("Second should not be null", second);

    Class<?> expectedClass = ClassUtil.loadClass(getTypeName());
    Assert.assertTrue("Expected an instance assignable from [" + expectedClass + "] but was [" + first.getClass() + "]",
        expectedClass.isAssignableFrom(first.getClass()));
    Assert.assertTrue("Expected an instance assignable from [" + expectedClass + "] but was [" + second.getClass() + "]",
        expectedClass.isAssignableFrom(second.getClass()));

    if (first.equals(second))
      second = drawDifferentFrom(first, getRandomGenerator());

    Assert.assertNotEquals(first, second);
  }

  /**
   * How many times to draw for a value different from one already drawn. A generator over a small set of values repeats
   * one by chance: JobStateReason has 29, and ten draws all equal to the first come up about once in 10^14 (#237).
   */
  static final int DRAWS_FOR_A_DIFFERENT_VALUE = 10;

  /**
   * @return the first value drawn that differs from {@code first}, or the last value drawn when none of
   *     {@link #DRAWS_FOR_A_DIFFERENT_VALUE} draws does.
   */
  static Object drawDifferentFrom(Object first, RandomGenerator generator) {
    Object drawn = generator.doGenerate(null);
    for (int draws = 1; first.equals(drawn) && draws < DRAWS_FOR_A_DIFFERENT_VALUE; draws++)
      drawn = generator.doGenerate(null);
    return drawn;
  }

  @Test
  public void end2end() {
    assumeClassIsLoaded();

    final Class<?> type = ClassUtil.loadClass(getTypeName());
    if (expectRefusal()) {
      JdkEncapsulation.assertRefusedNaming(getAddOpensFlag(), new Runnable() {
        public void run() {
          RandomFactory.getRandomValue(type);
        }
      });
      return;
    }
    Object instance = RandomFactory.getRandomValue(type);
    Assert.assertNotNull("Should not generated null", instance);
    Assert.assertTrue("Should generate compatible type", type.isAssignableFrom(instance.getClass()));
  }
}
