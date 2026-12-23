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

import java.util.Collections;
import java.util.Map;

import com.openpojo.reflection.PojoField;

/**
 * The constructor arguments that a class's final fields are assigned from, as found by {@link ConstructorBinder}.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class ConstructorBindings {
  private final Map<String, ConstructorBinding> bindingsByField;
  private final Map<String, RuntimeException> asmRefusalsByField;

  ConstructorBindings(final Map<String, ConstructorBinding> bindingsByField,
                      final Map<String, RuntimeException> asmRefusalsByField) {
    this.bindingsByField = Collections.unmodifiableMap(bindingsByField);
    this.asmRefusalsByField = Collections.unmodifiableMap(asmRefusalsByField);
  }

  /**
   * A field's declaring class and name, so that a field hiding a parent's is told apart from it.
   */
  static String keyOf(final PojoField pojoField) {
    return pojoField.getDeclaringPojoClass().getName() + "#" + pojoField.getName();
  }

  /**
   * @param pojoField
   *     a field of the class these bindings were made for.
   * @return the binding for that field, or null when no constructor argument is assigned straight to it.
   * @throws RuntimeException
   *     the refusal to generate a subclass, when the field has no binding and a constructor that might have bound it
   *     needed ASM, which is missing, unsupported or could not open the class.
   */
  public ConstructorBinding get(final PojoField pojoField) {
    final RuntimeException asmRefusal = asmRefusalsByField.get(keyOf(pojoField));
    if (asmRefusal != null)
      throw asmRefusal;
    return bindingsByField.get(keyOf(pojoField));
  }

  @Override
  public String toString() {
    return "ConstructorBindings " + bindingsByField;
  }
}
