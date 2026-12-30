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

package com.openpojo.reflection.filters;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.internal.runtime.JavaTypes;

/**
 * This filter will filter out any non-concrete class (i.e. interface, Enum and Abstract), and the class the compiler
 * makes for an enum constant that has a body (such as {@code Operation$1} for {@code ADD { ... }}).
 *
 * @author oshoukry
 */
public class FilterNonConcrete implements PojoClassFilter {

  public boolean include(final PojoClass pojoClass) {
    return pojoClass.isConcrete() && !JavaTypes.isEnumConstantBody(pojoClass.getClazz());
  }

  @Override
  public boolean equals(Object o) {
    return this == o || !(o == null || getClass() != o.getClass());
  }

  @Override
  public int hashCode() {
    return this.getClass().hashCode();
  }

}
