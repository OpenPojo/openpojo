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

package com.openpojo.reflection.internal.bytecode.asm;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;

public class ConstructorSignatureTest {
  private static final String SAMPLES = ConstructorSignatureTest.class.getName().replace('.', '/');

  @Test
  public void aConstructorWithoutGenericParametersHasNone() {
    assertThat(signatureOf(Plain.class), is(nullValue()));
  }

  @Test
  public void aConstructorWithoutParametersHasNone() {
    assertThat(signatureOf(WithoutParameters.class), is(nullValue()));
  }

  @Test
  public void aConstructorWhoseOnlyGenericParameterIsATypeVariableHasNone() {
    assertThat(signatureOf(OnlyAVariable.class), is(nullValue()));
  }

  @Test
  public void aParameterizedTypeKeepsItsArguments() {
    assertThat(signatureOf(ListOfString.class), is("(Ljava/util/List<Ljava/lang/String;>;)V"));
  }

  @Test
  public void primitivesArraysAndNestedArgumentsAreWrittenAsTheyAreDeclared() {
    assertThat(signatureOf(Mixed.class), is("(I[Ljava/lang/String;Ljava/util/Map<Ljava/lang/String;Ljava/util/List<"
        + "Ljava/lang/Integer;>;>;[[JZ)V"));
  }

  @Test
  public void aTypeVariableWithoutABoundIsWrittenAsObject() {
    assertThat(signatureOf(Unbounded.class), is("(Ljava/lang/Object;Ljava/util/List<Ljava/lang/Object;>;)V"));
  }

  @Test
  public void aTypeVariableIsWrittenAsTheClassItIsBoundTo() {
    assertThat(signatureOf(BoundToNumber.class), is("(Ljava/lang/Number;Ljava/util/List<Ljava/lang/Number;>;)V"));
  }

  @Test
  public void aTypeVariableBoundToAParameterizedTypeIsWrittenAsItsRawClass() {
    assertThat(signatureOf(BoundToComparable.class),
        is("(Ljava/lang/Comparable;Ljava/util/List<Ljava/lang/Comparable;>;)V"));
  }

  @Test
  public void aTypeVariableBoundToAnotherIsWrittenAsTheClassThatOneIsBoundTo() {
    assertThat(signatureOf(BoundToAnother.class), is("(Ljava/lang/Number;Ljava/util/List<Ljava/lang/Number;>;)V"));
  }

  @Test
  public void aTypeVariableOfTheConstructorIsWrittenAsTheClassItIsBoundTo() {
    assertThat(signatureOf(OwnVariable.class),
        is("(Ljava/lang/CharSequence;Ljava/util/List<Ljava/lang/CharSequence;>;)V"));
  }

  @Test
  public void wildcardsKeepTheirBounds() {
    assertThat(signatureOf(Wildcards.class), is("(Ljava/util/List<+Ljava/lang/Number;>;Ljava/util/List<"
        + "-Ljava/lang/Integer;>;Ljava/util/List<*>;)V"));
  }

  @Test
  public void aWildcardBoundedByATypeVariableIsBoundedByTheClassThatOneIsBoundTo() {
    assertThat(signatureOf(WildcardsOfAVariable.class), is("(Ljava/util/List<+Ljava/lang/Number;>;Ljava/util/List<"
        + "-Ljava/lang/Number;>;)V"));
  }

  @Test
  public void genericArraysKeepTheirComponents() {
    assertThat(signatureOf(GenericArrays.class), is("([Ljava/util/List<Ljava/lang/String;>;[Ljava/lang/Object;"
        + "[[Ljava/util/List<Ljava/lang/Object;>;)V"));
  }

  @Test
  public void aNestedClassOfAPlainClassIsWrittenByItsOwnName() {
    assertThat(signatureOf(EntryOfMap.class),
        is("(Ljava/util/Map$Entry<Ljava/lang/String;Ljava/lang/Integer;>;)V"));
  }

  @Test
  public void anInnerClassOfAGenericClassIsWrittenAfterItsOuterClass() {
    assertThat(signatureOf(InnerOfGeneric.class), is("(L" + SAMPLES + "$Outer<Ljava/lang/String;>.Inner<"
        + "Ljava/lang/Integer;>.Innermost<Ljava/lang/Long;>;)V"));
  }

  @Test
  public void anInnerClassTakesItsEnclosingInstanceFirst() {
    assertThat(signatureOf(InnerWithAGenericParameter.class),
        is("(L" + SAMPLES + ";Ljava/util/List<Ljava/lang/String;>;)V"));
  }

  @Test
  public void anInnerClassOfAGenericClassTakesItsEnclosingInstanceFirst() {
    assertThat(signatureOf(GenericOuter.Inner.class),
        is("(L" + SAMPLES + "$GenericOuter;Ljava/lang/Object;Ljava/util/List<Ljava/lang/Object;>;)V"));
  }

  @Test
  public void aLocalClassThatCapturesAVariableHasNone() {
    assertThat(signatureOf(aLocalClassCapturing("a value")), is(nullValue()));
  }

  @Test
  public void anInnerClassWithoutGenericParametersHasNone() {
    assertThat(signatureOf(InnerPlain.class), is(nullValue()));
  }

  private static String signatureOf(Class<?> sample) {
    return ConstructorSignature.of(sample.getDeclaredConstructors()[0]);
  }

  public static class Plain {
    public Plain(String name, int count, long[] values) {
    }
  }

  public static class WithoutParameters {
    public WithoutParameters() {
    }
  }

  public static class OnlyAVariable<T extends Number> {
    public OnlyAVariable(T one, T[] many, int count) {
    }
  }

  public static class ListOfString {
    public ListOfString(List<String> names) {
    }
  }

  public static class Mixed {
    public Mixed(int count, String[] names, Map<String, List<Integer>> counts, long[][] grid, boolean flag) {
    }
  }

  public static class Unbounded<T> {
    public Unbounded(T one, List<T> many) {
    }
  }

  public static class BoundToNumber<T extends Number> {
    public BoundToNumber(T one, List<T> many) {
    }
  }

  public static class BoundToComparable<T extends Comparable<T>> {
    public BoundToComparable(T one, List<T> many) {
    }
  }

  public static class BoundToAnother<A extends Number, B extends A> {
    public BoundToAnother(B one, List<B> many) {
    }
  }

  public static class OwnVariable {
    public <U extends CharSequence> OwnVariable(U one, List<U> many) {
    }
  }

  public static class Wildcards {
    public Wildcards(List<? extends Number> upper, List<? super Integer> lower, List<?> any) {
    }
  }

  public static class WildcardsOfAVariable<T extends Number> {
    public WildcardsOfAVariable(List<? extends T> upper, List<? super T> lower) {
    }
  }

  public static class GenericArrays<T> {
    public GenericArrays(List<String>[] lists, T[] values, List<T>[][] grid) {
    }
  }

  public static class EntryOfMap {
    public EntryOfMap(Map.Entry<String, Integer> entry) {
    }
  }

  public static class Outer<A> {
    public class Inner<B> {
      public class Innermost<C> {
      }
    }
  }

  public static class InnerOfGeneric {
    public InnerOfGeneric(Outer<String>.Inner<Integer>.Innermost<Long> innermost) {
    }
  }

  public class InnerWithAGenericParameter {
    public InnerWithAGenericParameter(List<String> names) {
    }
  }

  public static class GenericOuter<A> {
    public class Inner {
      public Inner(A one, List<A> many) {
      }
    }
  }

  /**
   * The compiler adds a parameter for the variable the class captures, and its signature leaves that one out.
   */
  private static Class<?> aLocalClassCapturing(final String captured) {
    class Local {
      Local(List<String> names) {
        names.add(captured);
      }
    }
    return Local.class;
  }

  public class InnerPlain {
    public InnerPlain(String name) {
    }
  }
}
