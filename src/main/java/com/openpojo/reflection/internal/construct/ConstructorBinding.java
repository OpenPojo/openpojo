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

package com.openpojo.reflection.internal.construct;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;

/**
 * One final field's link to the constructor argument it is assigned from.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class ConstructorBinding {
  private static final int ATTEMPTS_FOR_A_NON_NULL_VALUE = 20;

  private final PojoClass pojoClass;
  private final PojoMethod constructor;
  private final int parameterIndex;

  ConstructorBinding(final PojoClass pojoClass, final PojoMethod constructor, final int parameterIndex) {
    this.pojoClass = pojoClass;
    this.constructor = constructor;
    this.parameterIndex = parameterIndex;
  }

  public PojoMethod getConstructor() {
    return constructor;
  }

  public int getParameterIndex() {
    return parameterIndex;
  }

  /**
   * @return a new instance built through this constructor from fresh random arguments; the bound argument is never
   * null.
   */
  public Object newInstance() {
    return newInstance(newArguments());
  }

  /**
   * @return a new instance built through this constructor from the arguments given.
   */
  public Object newInstance(final Object[] arguments) {
    return InstanceFactory.getInstance(pojoClass, arguments);
  }

  /**
   * @return the arguments given with a fresh random value, never null, in place of the bound one, so an instance
   * built from them differs from one built from the arguments given in what the bound argument sets only.
   */
  public Object[] withAnotherBoundArgument(final Object[] arguments) {
    final Object[] changed = arguments.clone();
    changed[parameterIndex] = newArguments()[parameterIndex];
    return changed;
  }

  /**
   * @return fresh random arguments for this constructor; the bound argument is never null.
   */
  public Object[] newArguments() {
    final Object[] arguments = ConstructorArguments.random(pojoClass, constructor);
    for (int attempt = 0; arguments[parameterIndex] == null && attempt < ATTEMPTS_FOR_A_NON_NULL_VALUE; attempt++)
      arguments[parameterIndex] = RandomFactory.getRandomValue(constructor.getPojoParameters().get(parameterIndex));

    if (arguments[parameterIndex] == null)
      throw ReflectionException.getInstance("Could not generate a non-null value for " + this);
    return arguments;
  }

  @Override
  public String toString() {
    return "argument [" + parameterIndex + "] of constructor [" + constructor + "]";
  }
}
