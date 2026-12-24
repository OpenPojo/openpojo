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
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.construct.sampleclasses.AClassWithConstructorsOfOneLength;
import com.openpojo.reflection.construct.sampleclasses.AnAbstractClassWithACopyConstructor;
import com.openpojo.reflection.internal.bytecode.ByteCodeFactory;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * The JVM lists a class's constructors in an order that can change from one start to the next. OpenPojo lists those
 * that do not take their own class before those that do, each group fewest parameters first, and those with the same
 * number by the names of their parameter types.
 */
public class ConstructorOrderTest {
  private static final Class<?> SAMPLE = AClassWithConstructorsOfOneLength.class;
  private static final Class<?> TAKER = ATakerOfItsOwnClass.class;
  private final ConstructorOrder order = new ConstructorOrder();

  @Test
  public void fewerParametersComeFirst() throws Exception {
    final Constructor<?> one = SAMPLE.getConstructor(String.class);
    final Constructor<?> two = SAMPLE.getConstructor(String.class, int.class);

    assertThat(order.compare(one, two) < 0, is(true));
    assertThat(order.compare(two, one) > 0, is(true));
  }

  @Test
  public void theSameNumberOfParametersGoesByTheNamesOfTheirTypes() throws Exception {
    final Constructor<?> ofString = SAMPLE.getConstructor(String.class);
    final Constructor<?> ofBigDecimal = SAMPLE.getConstructor(BigDecimal.class);

    assertThat(order.compare(ofString, ofBigDecimal) < 0, is(true));
    assertThat(order.compare(ofBigDecimal, ofString) > 0, is(true));
  }

  @Test
  public void theFirstParameterTypeThatDiffersDecides() throws Exception {
    final Constructor<?> endingInInt = SAMPLE.getConstructor(String.class, int.class);
    final Constructor<?> endingInLong = SAMPLE.getConstructor(String.class, long.class);

    assertThat(order.compare(endingInInt, endingInLong) < 0, is(true));
    assertThat(order.compare(endingInLong, endingInInt) > 0, is(true));
  }

  @Test
  public void aLaterParameterTypeDoesNotOverrideAnEarlierOne() throws Exception {
    final Constructor<?> stringThenLong = SAMPLE.getConstructor(String.class, long.class);
    final Constructor<?> bigDecimalThenInt = SAMPLE.getConstructor(BigDecimal.class, int.class);

    assertThat(order.compare(stringThenLong, bigDecimalThenInt) < 0, is(true));
    assertThat(order.compare(bigDecimalThenInt, stringThenLong) > 0, is(true));
  }

  @Test
  public void aPrimitiveTypeGoesByItsNameAmongClassNames() throws Exception {
    final Constructor<?> ofInt = APrimitiveAmongClasses.class.getDeclaredConstructor(int.class);
    final Constructor<?> ofString = APrimitiveAmongClasses.class.getDeclaredConstructor(String.class);
    final Constructor<?> ofLong = APrimitiveAmongClasses.class.getDeclaredConstructor(long.class);

    assertThat(order.compare(ofInt, ofString) < 0, is(true));
    assertThat(order.compare(ofString, ofLong) < 0, is(true));
  }

  @Test
  public void aConstructorThatTakesItsOwnClassComesAfterAnotherOfItsLength() throws Exception {
    final Constructor<?> ofItsOwnClass = TAKER.getDeclaredConstructor(TAKER);
    final Constructor<?> ofBigDecimal = TAKER.getDeclaredConstructor(BigDecimal.class);

    assertThat(order.compare(ofBigDecimal, ofItsOwnClass) < 0, is(true));
    assertThat(order.compare(ofItsOwnClass, ofBigDecimal) > 0, is(true));
  }

  @Test
  public void aConstructorThatTakesItsOwnClassComesAfterALongerOneThatDoesNot() throws Exception {
    final Constructor<?> ofItsOwnClass = TAKER.getDeclaredConstructor(TAKER);
    final Constructor<?> ofTwoStrings = TAKER.getDeclaredConstructor(String.class, String.class);

    assertThat(order.compare(ofTwoStrings, ofItsOwnClass) < 0, is(true));
    assertThat(order.compare(ofItsOwnClass, ofTwoStrings) > 0, is(true));
  }

  @Test
  public void ofTwoThatTakeTheirOwnClassTheOneWithFewerParametersComesFirst() throws Exception {
    final Constructor<?> ofItsOwnClass = TAKER.getDeclaredConstructor(TAKER);
    final Constructor<?> ofItsOwnClassAndAString = TAKER.getDeclaredConstructor(TAKER, String.class);

    assertThat(order.compare(ofItsOwnClass, ofItsOwnClassAndAString) < 0, is(true));
    assertThat(order.compare(ofItsOwnClassAndAString, ofItsOwnClass) > 0, is(true));
  }

  @Test
  public void itsOwnClassAsAnyParameterCountsAsTakingItsOwnClass() throws Exception {
    final Constructor<?> ofTwoStrings = TAKER.getDeclaredConstructor(String.class, String.class);
    final Constructor<?> endingInItsOwnClass = TAKER.getDeclaredConstructor(String.class, TAKER);

    assertThat(order.compare(ofTwoStrings, endingInItsOwnClass) < 0, is(true));
    assertThat(order.compare(endingInItsOwnClass, ofTwoStrings) > 0, is(true));
  }

  @Test
  public void anArrayOfItsOwnClassCountsAsTakingItsOwnClass() throws Exception {
    final Constructor<?> ofBigDecimal = TAKER.getDeclaredConstructor(BigDecimal.class);
    final Constructor<?> ofAnArrayOfItsOwnClass = TAKER.getDeclaredConstructor(ATakerOfItsOwnClass[].class);
    final Constructor<?> ofAGridOfItsOwnClass = TAKER.getDeclaredConstructor(ATakerOfItsOwnClass[][].class);

    assertThat(order.compare(ofBigDecimal, ofAnArrayOfItsOwnClass) < 0, is(true));
    assertThat(order.compare(ofAnArrayOfItsOwnClass, ofBigDecimal) > 0, is(true));
    assertThat(order.compare(ofBigDecimal, ofAGridOfItsOwnClass) < 0, is(true));
    assertThat(order.compare(ofAGridOfItsOwnClass, ofBigDecimal) > 0, is(true));
  }

  @Test
  public void twoConstructorsThatTakeTheirOwnClassGoByTheNamesOfTheirParameterTypes() throws Exception {
    final Constructor<?> startingWithItsOwnClass = TAKER.getDeclaredConstructor(TAKER, String.class);
    final Constructor<?> endingInItsOwnClass = TAKER.getDeclaredConstructor(String.class, TAKER);

    assertThat(order.compare(startingWithItsOwnClass, endingInItsOwnClass) < 0, is(true));
    assertThat(order.compare(endingInItsOwnClass, startingWithItsOwnClass) > 0, is(true));
  }

  @Test
  public void theGeneratedSubclassOfAnAbstractClassTakesItsOwnClassWhenItTakesTheAbstractOne() throws Exception {
    final Class<?> generated = ByteCodeFactory.getSubClass(AnAbstractClassWithACopyConstructor.class);
    final Constructor<?> ofTheAbstractClass = generated.getConstructor(AnAbstractClassWithACopyConstructor.class);
    final Constructor<?> ofBigDecimal = generated.getConstructor(BigDecimal.class);

    assertThat(order.compare(ofBigDecimal, ofTheAbstractClass) < 0, is(true));
    assertThat(order.compare(ofTheAbstractClass, ofBigDecimal) > 0, is(true));
  }

  @Test
  public void anArrayComesBeforeAPrimitiveAndAJavaClass() throws Exception {
    final Constructor<?> ofStringArray = APrimitiveAmongClasses.class.getDeclaredConstructor(String[].class);
    final Constructor<?> ofInt = APrimitiveAmongClasses.class.getDeclaredConstructor(int.class);
    final Constructor<?> ofString = APrimitiveAmongClasses.class.getDeclaredConstructor(String.class);

    assertThat(order.compare(ofStringArray, ofInt) < 0, is(true));
    assertThat(order.compare(ofStringArray, ofString) < 0, is(true));
  }

  @Test
  public void aConstructorIsEqualToItself() throws Exception {
    assertThat(order.compare(SAMPLE.getConstructor(String.class), SAMPLE.getConstructor(String.class)), is(0));
    assertThat(order.compare(SAMPLE.getConstructor(String.class, long.class),
        SAMPLE.getConstructor(String.class, long.class)), is(0));
  }

  @Test
  public void everyOrderTheJvmCouldListThemInSortsToTheSameOne() {
    final List<List<Constructor<?>>> everyOrder = new ArrayList<List<Constructor<?>>>();
    addEveryOrder(new ArrayList<Constructor<?>>(),
        Arrays.<Constructor<?>>asList(SAMPLE.getDeclaredConstructors()), everyOrder);
    assertThat(everyOrder.size(), is(5 * 4 * 3 * 2));

    for (final List<Constructor<?>> listed : everyOrder) {
      Collections.sort(listed, order);
      assertThat(parameterTypesOf(listed),
          is("[(String), (BigDecimal), (String, int), (String, long), (BigDecimal, int)]"));
    }
  }

  private static void addEveryOrder(final List<Constructor<?>> placed, final List<Constructor<?>> left,
                                    final List<List<Constructor<?>>> everyOrder) {
    if (left.isEmpty()) {
      everyOrder.add(placed);
      return;
    }
    for (final Constructor<?> next : left) {
      final List<Constructor<?>> placedWithNext = new ArrayList<Constructor<?>>(placed);
      placedWithNext.add(next);
      final List<Constructor<?>> leftWithoutNext = new ArrayList<Constructor<?>>(left);
      leftWithoutNext.remove(next);
      addEveryOrder(placedWithNext, leftWithoutNext, everyOrder);
    }
  }

  private static String parameterTypesOf(final List<Constructor<?>> constructors) {
    final List<String> signatures = new ArrayList<String>();
    for (final Constructor<?> constructor : constructors) {
      final StringBuilder signature = new StringBuilder("(");
      for (final Class<?> type : constructor.getParameterTypes())
        signature.append(signature.length() > 1 ? ", " : "").append(type.getSimpleName());
      signatures.add(signature.append(")").toString());
    }
    return signatures.toString();
  }

  /**
   * By name, {@code [Ljava.lang.String;} is before {@code int}, which is before {@code java.lang.String}, which is
   * before {@code long}.
   */
  private static final class APrimitiveAmongClasses {
    private final Object value;

    private APrimitiveAmongClasses(final long value) {
      this.value = value;
    }

    private APrimitiveAmongClasses(final String value) {
      this.value = value;
    }

    private APrimitiveAmongClasses(final int value) {
      this.value = value;
    }

    private APrimitiveAmongClasses(final String... values) {
      this.value = values;
    }

    @Override
    public String toString() {
      return String.valueOf(value);
    }
  }

  /**
   * By name, this class is before {@code java.lang.String} and {@code java.math.BigDecimal}.
   */
  private static final class ATakerOfItsOwnClass {
    private final Object value;

    private ATakerOfItsOwnClass(final ATakerOfItsOwnClass other) {
      this.value = other;
    }

    private ATakerOfItsOwnClass(final BigDecimal amount) {
      this.value = amount;
    }

    private ATakerOfItsOwnClass(final ATakerOfItsOwnClass... others) {
      this.value = others;
    }

    private ATakerOfItsOwnClass(final ATakerOfItsOwnClass[][] grid) {
      this.value = grid;
    }

    private ATakerOfItsOwnClass(final ATakerOfItsOwnClass other, final String name) {
      this.value = name + other;
    }

    private ATakerOfItsOwnClass(final String name, final ATakerOfItsOwnClass other) {
      this.value = name + other;
    }

    private ATakerOfItsOwnClass(final String first, final String second) {
      this.value = first + second;
    }

    @Override
    public String toString() {
      return String.valueOf(value);
    }
  }
}
