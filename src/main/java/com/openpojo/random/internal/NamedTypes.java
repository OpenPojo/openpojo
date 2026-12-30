/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

package com.openpojo.random.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.ClassUtil;

/**
 * Finds and creates the types a random generator knows by name only, since the running platform may not have them.
 */
public final class NamedTypes {

  /**
   * @param typeName
   *     The name of the type to find.
   * @param neededTypeNames
   *     The names of the types that must be there too, such as the one created for an interface.
   * @return the named type alone, or nothing when it or a type it needs is missing.
   */
  public static Collection<Class<?>> ifLoaded(String typeName, String... neededTypeNames) {
    List<Class<?>> types = new ArrayList<Class<?>>();
    if (ClassUtil.isClassLoaded(typeName) && areLoaded(neededTypeNames))
      types.add(ClassUtil.loadClass(typeName));
    return types;
  }

  /**
   * @param typeName
   *     The name of the collection class to create.
   * @param arguments
   *     The constructor's arguments; none for the no-argument constructor.
   * @return a new collection of that class.
   */
  public static Collection newCollection(String typeName, Object... arguments) {
    return (Collection) InstanceFactory.getInstance(PojoClassFactory.getPojoClass(ClassUtil.loadClass(typeName)),
        arguments);
  }

  private static boolean areLoaded(String... typeNames) {
    for (String typeName : typeNames)
      if (!ClassUtil.isClassLoaded(typeName))
        return false;
    return true;
  }

  private NamedTypes() {
    throw new UnsupportedOperationException(NamedTypes.class.getName() + " should not be constructed!");
  }
}
