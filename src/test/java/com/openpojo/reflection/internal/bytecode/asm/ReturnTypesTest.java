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

import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractSupplierOfANonPublicType;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;

public class ReturnTypesTest {
  private static final String NON_PUBLIC_ABSTRACT_NAMED = AnAbstractSupplierOfANonPublicType.class.getPackage()
      .getName() + ".ANonPublicAbstractNamed";

  @Test
  public void aNonGenericReturnTypeIsKept() throws Exception {
    assertThat(returnTypeOf("count", ACountedStringSupplier.class), equalTo((Object) int.class));
  }

  @Test
  public void aVariableBoundInAnInterfaceIsResolved() throws Exception {
    assertThat(returnTypeOf("get", ACountedStringSupplier.class), equalTo((Object) String.class));
  }

  @Test
  public void aVariableBoundThroughASuperclassIsResolved() throws Exception {
    assertThat(returnTypeOf("get", AnIntegerSupplier.class), equalTo((Object) Integer.class));
  }

  @Test
  public void aVariableBoundToAParameterizedTypeResolvesToItsRawClass() throws Exception {
    assertThat(returnTypeOf("get", AListSupplier.class), equalTo((Object) List.class));
  }

  @Test
  public void anArrayOfABoundVariableIsResolved() throws Exception {
    assertThat(returnTypeOf("all", ACountedStringSupplier.class), equalTo((Object) String[].class));
  }

  @Test
  public void anUnboundVariableIsErased() throws Exception {
    assertThat(returnTypeOf("get", AGenericSupplier.class), equalTo((Object) Object.class));
  }

  @Test
  public void aVariableBoundToANonPublicClassIsResolvedInsideItsPackage() throws Exception {
    assertThat(ReturnTypes.of(AnAbstractSupplierOfANonPublicType.class.getMethod("get"),
        AnAbstractSupplierOfANonPublicType.class, true), equalTo((Object) Class.forName(NON_PUBLIC_ABSTRACT_NAMED)));
  }

  @Test
  public void aVariableBoundToANonPublicClassIsErasedOutsideItsPackage() throws Exception {
    assertThat(ReturnTypes.of(AnAbstractSupplierOfANonPublicType.class.getMethod("get"),
        AnAbstractSupplierOfANonPublicType.class, false), equalTo((Object) Object.class));
  }

  private static Class<?> returnTypeOf(String methodName, Class<?> type) throws NoSuchMethodException {
    return ReturnTypes.of(type.getMethod(methodName), type, true);
  }

  interface Supplier<T> {
    T get();
  }

  interface ArraySupplier<T> {
    T[] all();
  }

  abstract static class ACountedStringSupplier implements Supplier<String>, ArraySupplier<String> {
    public abstract int count();
  }

  abstract static class AGenericSupplier<V> implements Supplier<V> {
  }

  abstract static class AnIntegerSupplier extends AGenericSupplier<Integer> {
  }

  abstract static class AListSupplier implements Supplier<List<String>> {
  }
}
