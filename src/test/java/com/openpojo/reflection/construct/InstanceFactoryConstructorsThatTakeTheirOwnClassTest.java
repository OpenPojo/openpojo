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

import java.util.ArrayList;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.sampleclasses.AClassWhoseConstructorsAllTakeItsOwnClass;
import com.openpojo.reflection.construct.sampleclasses.AClassWhoseOtherConstructorRefusesEveryValue;
import com.openpojo.reflection.construct.sampleclasses.AClassWithConstructorsThatTakeItsOwnClass;
import com.openpojo.reflection.construct.sampleclasses.ACopyConstructorShorterThanTheOther;
import com.openpojo.reflection.construct.sampleclasses.AnAbstractClassWhoseOtherConstructorIsPrivate;
import com.openpojo.reflection.construct.sampleclasses.AnAbstractClassWithACopyConstructorShorterThanTheOther;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * A constructor that takes its own class needs an instance of the class, so the least complete instance comes from
 * one that does not, however many parameters it has, and from one that does only when there is no other.
 */
public class InstanceFactoryConstructorsThatTakeTheirOwnClassTest {
  private final PojoClass pojoClass = PojoClassFactory.getPojoClass(AClassWithConstructorsThatTakeItsOwnClass.class);

  @Test
  public void constructorsThatDoNotTakeTheirOwnClassAreListedFirstThenFewestParametersFirst() {
    final List<String> listed = new ArrayList<String>();
    for (final PojoMethod constructor : pojoClass.getPojoConstructors())
      listed.add(constructor.getParameterTypes().length + (takesItsOwnClass(constructor) ? " with itself" : ""));

    assertThat(listed.toString(), is("[1, 2, 1 with itself, 2 with itself, 3 with itself]"));
  }

  @Test
  public void theLeastCompleteInstanceComesFromTheShortestThatDoesNotTakeItsOwnClass() {
    assertThat(((AClassWithConstructorsThatTakeItsOwnClass)
        InstanceFactory.getLeastCompleteInstance(pojoClass)).getMadeBy(), is("(int)"));
  }

  @Test
  public void theMostCompleteInstanceComesFromTheLongestThoughItTakesItsOwnClass() {
    assertThat(((AClassWithConstructorsThatTakeItsOwnClass)
        InstanceFactory.getMostCompleteInstance(pojoClass)).getMadeBy(), is("(itself, int, String)"));
  }

  @Test
  public void aShorterConstructorThatTakesItsOwnClassIsPassedOverForALongerOneThatDoesNot() {
    final PojoClass withACopyConstructor = PojoClassFactory.getPojoClass(ACopyConstructorShorterThanTheOther.class);

    assertThat(((ACopyConstructorShorterThanTheOther)
        InstanceFactory.getLeastCompleteInstance(withACopyConstructor)).getMadeBy(), is("(String, int)"));
  }

  @Test
  public void anAbstractClassIsNotMadeThroughItsShorterConstructorThatTakesItsOwnClass() {
    final PojoClass abstractClass = PojoClassFactory.getPojoClass(
        AnAbstractClassWithACopyConstructorShorterThanTheOther.class);

    assertThat(((AnAbstractClassWithACopyConstructorShorterThanTheOther)
        InstanceFactory.getLeastCompleteInstance(abstractClass)).getMadeBy(), is("(String, int)"));
  }

  @Test
  public void whenEveryConstructorTakesItsOwnClassTheShortestIsUsed() {
    final PojoClass node = PojoClassFactory.getPojoClass(AClassWhoseConstructorsAllTakeItsOwnClass.class);

    assertThat(((AClassWhoseConstructorsAllTakeItsOwnClass)
        InstanceFactory.getLeastCompleteInstance(node)).getMadeBy(), is("(itself)"));
    assertThat(((AClassWhoseConstructorsAllTakeItsOwnClass)
        InstanceFactory.getMostCompleteInstance(node)).getMadeBy(), is("(itself, String)"));
  }

  @Test
  public void aConstructorThatTakesItsOwnClassIsUsedWhenTheOtherCannotBeCalled() {
    final PojoClass abstractClass = PojoClassFactory.getPojoClass(AnAbstractClassWhoseOtherConstructorIsPrivate.class);

    assertThat(((AnAbstractClassWhoseOtherConstructorIsPrivate)
        InstanceFactory.getLeastCompleteInstance(abstractClass)).getMadeBy(), is("(itself)"));
  }

  @Test
  public void noOtherConstructorIsTriedWhenTheFirstListedThrows() {
    final PojoClass refusing = PojoClassFactory.getPojoClass(AClassWhoseOtherConstructorRefusesEveryValue.class);

    try {
      InstanceFactory.getLeastCompleteInstance(refusing);
      Assert.fail("The class was made though its first listed constructor refuses every value");
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("refuses every value"));
    }
  }

  private boolean takesItsOwnClass(final PojoMethod constructor) {
    for (final Class<?> type : constructor.getParameterTypes())
      if (type == pojoClass.getClazz())
        return true;
    return false;
  }
}
