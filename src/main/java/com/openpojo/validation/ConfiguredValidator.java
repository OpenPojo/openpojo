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

package com.openpojo.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.registry.internal.ScopedConfiguration;

final class ConfiguredValidator implements Validator {
  private final Validator validator;
  private final ScopedConfiguration configuration;

  ConfiguredValidator(Validator validator, ScopedConfiguration configuration) {
    this.validator = validator;
    this.configuration = configuration;
  }

  public void validate(PojoClass pojoClass) {
    validate(Collections.singletonList(pojoClass));
  }

  public void validate(List<PojoClass> pojoClasses) {
    ScopedConfiguration previous = configuration.enter();
    try {
      validator.validate(builtWithThisConfiguration(pojoClasses));
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  public List<PojoClass> validate(String packageName, PojoClassFilter... filters) {
    ScopedConfiguration previous = configuration.enter();
    try {
      return validator.validate(packageName, filters);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  public List<PojoClass> validateRecursively(String packageName, PojoClassFilter... filters) {
    ScopedConfiguration previous = configuration.enter();
    try {
      return validator.validateRecursively(packageName, filters);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  private List<PojoClass> builtWithThisConfiguration(List<PojoClass> pojoClasses) {
    if (configuration.getFieldPrefixes().isEmpty() && !configuration.areAccessorsCheckedByBytecode())
      return pojoClasses;
    List<PojoClass> rebuilt = new ArrayList<PojoClass>(pojoClasses.size());
    for (PojoClass pojoClass : pojoClasses)
      rebuilt.add(PojoClassFactory.getPojoClass(pojoClass.getClazz()));
    return rebuilt;
  }
}
