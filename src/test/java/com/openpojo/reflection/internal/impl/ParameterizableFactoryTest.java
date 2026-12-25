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

import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Beehtrix
 */
public class ParameterizableFactoryTest {

  public static class Bounded<T extends Number, R extends Comparable<R>> {
    private Set<R> set;
    private List<T[]> arrays;
    private List<List<String>[]> genericArrays;
    private Map<String, ? extends Collection<String>> map;
  }

  @Test
  public void parameterizableFactoryReturnsTheErasedClass() throws Exception {
    TypeVariable<?> comparableBound = Bounded.class.getTypeParameters()[1];
    Assert.assertEquals(Comparable.class, ParameterizableFactory.getInstance(comparableBound).getType());

    WildcardType wildcard = (WildcardType) ((ParameterizedType) genericTypeOf("map")).getActualTypeArguments()[1];
    Assert.assertEquals(Collection.class, ParameterizableFactory.getInstance(wildcard).getType());

    GenericArrayType genericArray =
        (GenericArrayType) ((ParameterizedType) genericTypeOf("arrays")).getActualTypeArguments()[0];
    Assert.assertEquals(Number[].class, ParameterizableFactory.getInstance(genericArray).getType());
  }

  private static Type genericTypeOf(String fieldName) throws Exception {
    Field field = Bounded.class.getDeclaredField(fieldName);
    return field.getGenericType();
  }
}
