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

import java.util.List;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.PojoParameter;
import com.openpojo.reflection.exception.ReflectionException;

/**
 * Random arguments for a constructor, shared by {@code InstanceFactory}, {@link ConstructorBinder} and
 * {@link ConstructorBinding}.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class ConstructorArguments {

  private ConstructorArguments() {
    throw new UnsupportedOperationException(ConstructorArguments.class.getName() + " should not be constructed!");
  }

  /**
   * @param pojoClass
   *     the class the constructor builds, named when an argument cannot be made.
   * @param constructor
   *     the constructor to make arguments for.
   * @return a random value for each of the constructor's parameters, in order.
   * @throws ReflectionException
   *     naming the class and the constructor, when a value cannot be made for one of the parameters.
   */
  public static Object[] random(final PojoClass pojoClass, final PojoMethod constructor) {
    try {
      List<PojoParameter> pojoParameterTypes = constructor.getPojoParameters();

      final Object[] parameters = new Object[pojoParameterTypes.size()];
      for (int i = 0; i < pojoParameterTypes.size(); i++)
        parameters[i] = RandomFactory.getRandomValue(pojoParameterTypes.get(i));

      return parameters;

    } catch (RuntimeException re) {
      throw ReflectionException.getInstance("Failed to create parameters to pass to constructor for class ["
          + pojoClass.getName()
          + "] using constructor ["
          + constructor
          + "]", re);
    }
  }
}
