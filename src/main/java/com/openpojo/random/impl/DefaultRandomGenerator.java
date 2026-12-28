/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.random.impl;

import java.util.Collection;

import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.exception.RandomGeneratorException;
import com.openpojo.random.internal.dynamic.ArrayRandomGenerator;
import com.openpojo.random.internal.dynamic.EnumRandomGenerator;
import com.openpojo.random.internal.dynamic.RandomInstanceFromInterfaceRandomGenerator;
import com.openpojo.random.internal.thread.GeneratedRandomValues;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.construct.PermittedSubclasses;
import com.openpojo.reflection.internal.runtime.JavaTypes;

/**
 * @author oshoukry
 * @deprecated OpenPojo registers its built-in generators itself, and they are not part of the API from 2.0. Get a value
 *     with {@code RandomFactory.getRandomValue(type)}; for a type of your own, implement {@code RandomGenerator}.
 *     Removed in 2.0.
 */
@Deprecated
public class DefaultRandomGenerator implements RandomGenerator {
  private final RandomInstanceFromInterfaceRandomGenerator interfaceRandomGenerator =
      RandomInstanceFromInterfaceRandomGenerator.getInstance();
  private final EnumRandomGenerator enumRandomGenerator = EnumRandomGenerator.getInstance();
  private final ArrayRandomGenerator arrayRandomGenerator = ArrayRandomGenerator.getInstance();

  public Collection<Class<?>> getTypes() {
    throw RandomGeneratorException.getInstance("UnImplemented, this default RandomGenerator should be registered as " +
        "Default, and has " + "no explicit Types declared");
  }

  public Object doGenerate(final Class<?> type) {
    if (PermittedSubclasses.areNeededFor(type)) {
      return PermittedSubclasses.makeOne(type, new PermittedSubclasses.Maker() {
        public Object make(Class<?> permittedSubclass) {
          if (GeneratedRandomValues.contains(permittedSubclass))
            return null;
          return RandomFactory.getRandomValue(permittedSubclass);
        }
      });
    }

    final PojoClass typePojoClass = PojoClassFactory.getPojoClass(type);
    if (typePojoClass.isInterface()) {
      return interfaceRandomGenerator.doGenerate(type);
    }

    if (typePojoClass.isEnum()) {
      return enumRandomGenerator.doGenerate(type);
    }

    if (JavaTypes.isEnumConstantBody(type)) {
      for (final Object constant : type.getSuperclass().getEnumConstants())
        if (constant.getClass() == type)
          return constant;
    }

    if (typePojoClass.isArray()) {
      return arrayRandomGenerator.doGenerate(type);
    }

    LoggerFactory.getLogger(DefaultRandomGenerator.class).debug("Creating basic instance for type=[{0}] using " +
        "InstanceFactory", type);
    return InstanceFactory.getLeastCompleteInstance(PojoClassFactory.getPojoClass(type));

  }
}
