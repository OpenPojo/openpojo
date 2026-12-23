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

package com.openpojo.reflection.internal.impl;

import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.sampleclasses.AClassWithConstructorsOfOneLength;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class PojoMethodFactoryTest {
  private static final String IN_ORDER = "[(String), (BigDecimal), (String, int), (String, long), (BigDecimal, int)]";

  @Test
  public void constructorsAreListedFewestParametersFirstThenByTheNamesOfTheirParameterTypes() {
    final List<PojoMethod> constructors = new ArrayList<PojoMethod>();
    for (final PojoMethod pojoMethod : PojoMethodFactory.getPojoMethods(AClassWithConstructorsOfOneLength.class))
      if (pojoMethod.isConstructor())
        constructors.add(pojoMethod);

    assertThat(parameterTypesOf(constructors), is(IN_ORDER));
  }

  @Test
  public void constructorsComeBeforeTheMethods() {
    boolean aMethodWasListed = false;
    for (final PojoMethod pojoMethod : PojoMethodFactory.getPojoMethods(AClassWithConstructorsOfOneLength.class)) {
      if (pojoMethod.isConstructor())
        assertThat("The constructor " + pojoMethod + " is listed after a method", aMethodWasListed, is(false));
      else
        aMethodWasListed = true;
    }
    assertThat(aMethodWasListed, is(true));
  }

  @Test
  public void aPojoClassListsItsConstructorsInThatOrder() {
    assertThat(parameterTypesOf(PojoClassFactory.getPojoClass(AClassWithConstructorsOfOneLength.class)
        .getPojoConstructors()), is(IN_ORDER));
  }

  @Test
  public void constructorsTheJvmListsInAnotherOrderArePutInOrder() throws Exception {
    final Class<?> sample = AClassWithConstructorsOfOneLength.class;
    final Constructor<?> ofString = sample.getConstructor(String.class);
    final Constructor<?> ofBigDecimal = sample.getConstructor(BigDecimal.class);
    final Constructor<?> ofStringAndInt = sample.getConstructor(String.class, int.class);
    final Constructor<?> ofStringAndLong = sample.getConstructor(String.class, long.class);
    final Constructor<?> ofBigDecimalAndInt = sample.getConstructor(BigDecimal.class, int.class);

    final Constructor<?>[] constructors = {
        ofBigDecimalAndInt, ofStringAndLong, ofStringAndInt, ofBigDecimal, ofString };

    PojoMethodFactory.putInOrder(constructors);

    assertThat(Arrays.<Constructor<?>>asList(constructors), is(Arrays.<Constructor<?>>asList(
        ofString, ofBigDecimal, ofStringAndInt, ofStringAndLong, ofBigDecimalAndInt)));
  }

  private static String parameterTypesOf(final List<PojoMethod> constructors) {
    final List<String> signatures = new ArrayList<String>();
    for (final PojoMethod constructor : constructors) {
      final StringBuilder signature = new StringBuilder("(");
      for (final Class<?> type : constructor.getParameterTypes())
        signature.append(signature.length() > 1 ? ", " : "").append(type.getSimpleName());
      signatures.add(signature.append(")").toString());
    }
    return signatures.toString();
  }
}
