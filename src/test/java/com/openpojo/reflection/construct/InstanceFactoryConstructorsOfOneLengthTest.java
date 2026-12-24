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

package com.openpojo.reflection.construct;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.construct.sampleclasses.AClassWithConstructorsOfOneLength;
import com.openpojo.reflection.construct.sampleclasses.ACopyConstructorAmongConstructorsOfOneLength;
import com.openpojo.reflection.construct.sampleclasses.APrimitiveAmongConstructorsOfOneLength;
import com.openpojo.reflection.construct.sampleclasses.AWiderConstructorAmongConstructorsOfOneLength;
import com.openpojo.reflection.construct.sampleclasses.AnAbstractClassWithACopyConstructor;
import com.openpojo.reflection.construct.sampleclasses.AnAbstractClassWithConstructorsOfOneLength;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * Among constructors with the same number of parameters, the one whose parameter type names come first is used, on
 * every JVM start: {@code java.lang.String} before {@code java.math.BigDecimal}, {@code int} before {@code long}.
 */
public class InstanceFactoryConstructorsOfOneLengthTest {
  private final PojoClass pojoClass = PojoClassFactory.getPojoClass(AClassWithConstructorsOfOneLength.class);

  @Test
  public void theLeastCompleteInstanceComesFromTheFirstOfTheShortest() {
    assertThat(madeBy(InstanceFactory.getLeastCompleteInstance(pojoClass)), is("(String)"));
  }

  @Test
  public void theMostCompleteInstanceComesFromTheFirstOfTheLongest() {
    assertThat(madeBy(InstanceFactory.getMostCompleteInstance(pojoClass)), is("(String, int)"));
  }

  @Test
  public void aNullArgumentGoesToTheFirstConstructorItFits() {
    assertThat(madeBy(InstanceFactory.getInstance(pojoClass, (Object) null)), is("(String)"));
  }

  @Test
  public void anAbstractClassIsMadeThroughTheSameConstructorOfItsGeneratedSubclass() {
    final PojoClass abstractClass = PojoClassFactory.getPojoClass(AnAbstractClassWithConstructorsOfOneLength.class);

    assertThat(madeByOfAbstract(InstanceFactory.getLeastCompleteInstance(abstractClass)), is("(String)"));
    assertThat(madeByOfAbstract(InstanceFactory.getMostCompleteInstance(abstractClass)), is("(String)"));
    assertThat(madeByOfAbstract(InstanceFactory.getInstance(abstractClass, (Object) null)), is("(String)"));
  }

  @Test
  public void aConstructorThatTakesItsOwnClassIsNotTheFirstOfItsLength() {
    final PojoClass withACopyConstructor = PojoClassFactory.getPojoClass(
        ACopyConstructorAmongConstructorsOfOneLength.class);

    assertThat(((ACopyConstructorAmongConstructorsOfOneLength)
        InstanceFactory.getLeastCompleteInstance(withACopyConstructor)).getMadeBy(), is("(BigDecimal)"));
    assertThat(((ACopyConstructorAmongConstructorsOfOneLength)
        InstanceFactory.getMostCompleteInstance(withACopyConstructor)).getMadeBy(), is("(BigDecimal)"));
    assertThat(((ACopyConstructorAmongConstructorsOfOneLength)
        InstanceFactory.getInstance(withACopyConstructor, (Object) null)).getMadeBy(), is("(BigDecimal)"));
  }

  @Test
  public void anAbstractClassIsNotMadeThroughItsConstructorThatTakesItsOwnClass() {
    final PojoClass abstractClass = PojoClassFactory.getPojoClass(AnAbstractClassWithACopyConstructor.class);

    assertThat(((AnAbstractClassWithACopyConstructor)
        InstanceFactory.getLeastCompleteInstance(abstractClass)).getMadeBy(), is("(BigDecimal)"));
    assertThat(((AnAbstractClassWithACopyConstructor)
        InstanceFactory.getMostCompleteInstance(abstractClass)).getMadeBy(), is("(BigDecimal)"));
  }

  @Test
  public void aNullArgumentToAnAbstractClassDoesNotGoToItsConstructorThatTakesItsOwnClass() {
    final PojoClass abstractClass = PojoClassFactory.getPojoClass(AnAbstractClassWithACopyConstructor.class);

    assertThat(((AnAbstractClassWithACopyConstructor)
        InstanceFactory.getInstance(abstractClass, (Object) null)).getMadeBy(), is("(BigDecimal)"));
  }

  @Test
  public void anArgumentThatFitsTwoConstructorsGoesToTheFirstOfThemNotToTheOneOfItsOwnType() {
    final PojoClass withAWiderConstructor = PojoClassFactory.getPojoClass(
        AWiderConstructorAmongConstructorsOfOneLength.class);

    assertThat(((AWiderConstructorAmongConstructorsOfOneLength)
        InstanceFactory.getInstance(withAWiderConstructor, "text")).getMadeBy(), is("(Object)"));
  }

  @Test
  public void aNullArgumentDoesNotGoToAConstructorThatTakesAPrimitive() {
    final PojoClass withAPrimitive = PojoClassFactory.getPojoClass(APrimitiveAmongConstructorsOfOneLength.class);

    assertThat(((APrimitiveAmongConstructorsOfOneLength)
        InstanceFactory.getInstance(withAPrimitive, (Object) null)).getMadeBy(), is("(String)"));
    assertThat(((APrimitiveAmongConstructorsOfOneLength)
        InstanceFactory.getInstance(withAPrimitive, 7)).getMadeBy(), is("(int)"));
  }

  @Test
  public void aNullArgumentFitsNoConstructorOfAClassThatOnlyTakesAPrimitive() {
    final PojoClass onlyAPrimitive = PojoClassFactory.getPojoClass(TakesOnlyAPrimitive.class);

    try {
      InstanceFactory.getInstance(onlyAPrimitive, (Object) null);
      Assert.fail("A null was given to a constructor that takes an int");
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("No matching constructor for ["));
    }
  }

  private static String madeBy(final Object instance) {
    return ((AClassWithConstructorsOfOneLength) instance).getMadeBy();
  }

  private static String madeByOfAbstract(final Object instance) {
    return ((AnAbstractClassWithConstructorsOfOneLength) instance).getMadeBy();
  }

  private static final class TakesOnlyAPrimitive {
    private final int number;

    private TakesOnlyAPrimitive(final int number) {
      this.number = number;
    }

    @Override
    public String toString() {
      return String.valueOf(number);
    }
  }
}
