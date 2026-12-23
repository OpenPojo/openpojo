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

package com.openpojo.reflection.internal.type;

import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.random.collection.set.EnumSetRandomGenerator;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.PojoParameter;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.impl.ParameterizableFactory;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class ResolverTest {

  public static class Bounded<T extends Number, R extends Comparable<R>, E extends Enum<E>> {
    private Set<R> set;
    private List<T[]> arrays;
    private List<List<String>[]> genericArrays;
    private Map<String, ? extends Collection<String>> map;
    private List<? super Integer> lower;
    private EnumSet<E> enumSet;
  }

  public static class Holder<T extends Comparable<T>> {
    private final T value;

    public Holder(T value) {
      this.value = value;
    }

    public T getValue() {
      return value;
    }
  }

  @Test
  public void eraseOfClassReturnsTheClass() {
    Assert.assertEquals(String.class, Resolver.erase(String.class));
  }

  @Test
  public void eraseOfParameterizedTypeReturnsItsRawType() throws Exception {
    Type setType = genericTypeOf("set");
    Assert.assertTrue(setType instanceof ParameterizedType);
    Assert.assertEquals(Set.class, Resolver.erase(setType));
  }

  @Test
  public void eraseOfTypeVariableReturnsItsErasedBound() {
    TypeVariable<?>[] variables = Bounded.class.getTypeParameters();
    Assert.assertEquals(Number.class, Resolver.erase(variables[0]));
    Assert.assertEquals(Comparable.class, Resolver.erase(variables[1]));
  }

  @Test
  public void eraseOfWildcardReturnsItsErasedFirstBound() throws Exception {
    Type lowerBound = ((ParameterizedType) genericTypeOf("lower")).getActualTypeArguments()[0];
    Assert.assertTrue(lowerBound instanceof WildcardType);
    Assert.assertEquals(Integer.class, Resolver.erase(lowerBound));

    Type upperBound = ((ParameterizedType) genericTypeOf("map")).getActualTypeArguments()[1];
    Assert.assertTrue(upperBound instanceof WildcardType);
    Assert.assertEquals(Collection.class, Resolver.erase(upperBound));
  }

  @Test
  public void eraseOfGenericArrayReturnsAnArrayOfTheErasedComponent() throws Exception {
    Type boundedArray = ((ParameterizedType) genericTypeOf("arrays")).getActualTypeArguments()[0];
    Assert.assertTrue(boundedArray instanceof GenericArrayType);
    Assert.assertEquals(Number[].class, Resolver.erase(boundedArray));

    Type parameterizedArray = ((ParameterizedType) genericTypeOf("genericArrays")).getActualTypeArguments()[0];
    Assert.assertTrue(parameterizedArray instanceof GenericArrayType);
    Assert.assertEquals(List[].class, Resolver.erase(parameterizedArray));
  }

  @Test
  public void resolversReturnClassesForTypeVariablesWildcardsAndGenericArrays() throws Exception {
    TypeVariable<?> comparableBound = Bounded.class.getTypeParameters()[1];
    TypeVariableResolver typeVariableResolver = new TypeVariableResolver();
    Assert.assertEquals(Comparable.class, typeVariableResolver.resolveType(comparableBound));
    Assert.assertEquals(Comparable.class, typeVariableResolver.getEnclosingType(comparableBound));
    Assert.assertEquals(Comparable.class, Resolver.resolve(comparableBound));

    WildcardType wildcard = (WildcardType) ((ParameterizedType) genericTypeOf("map")).getActualTypeArguments()[1];
    WildcardTypeResolver wildcardTypeResolver = new WildcardTypeResolver();
    Assert.assertEquals(Collection.class, wildcardTypeResolver.resolveType(wildcard));
    Assert.assertEquals(Collection.class, wildcardTypeResolver.getEnclosingType(wildcard));
    Assert.assertEquals(Collection.class, Resolver.getEnclosingType(wildcard));

    GenericArrayType genericArray =
        (GenericArrayType) ((ParameterizedType) genericTypeOf("arrays")).getActualTypeArguments()[0];
    Assert.assertEquals(Number[].class, new GenericArrayTypeResolver().resolveType(genericArray));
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

  @Test
  public void pojoParameterReturnsTheErasedClassOfABoundedConstructorParameter() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Holder.class);
    PojoMethod constructor = pojoClass.getPojoConstructors().get(0);
    PojoParameter parameter = constructor.getPojoParameters().get(0);
    Assert.assertEquals(Comparable.class, parameter.getType());
  }

  @Test
  @SuppressWarnings({ "rawtypes", "unchecked" })
  public void enumSetGeneratorFallsBackToAnEnumSetWhenTheParameterErasesToANonEnum() {
    final TypeVariable<?> enumBound = Bounded.class.getTypeParameters()[2];
    Parameterizable parameterizable = new Parameterizable() {
      public Class<?> getType() {
        return EnumSet.class;
      }

      public boolean isParameterized() {
        return true;
      }

      public List<Type> getParameterTypes() {
        return Collections.<Type>singletonList(enumBound);
      }
    };

    Collection generated = EnumSetRandomGenerator.getInstance().doGenerate(parameterizable);
    Assert.assertTrue(generated instanceof EnumSet);
    Assert.assertFalse(generated.isEmpty());
  }

  private static Type genericTypeOf(String fieldName) throws Exception {
    Field field = Bounded.class.getDeclaredField(fieldName);
    return field.getGenericType();
  }
}
