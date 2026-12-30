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

package com.openpojo.validation.test.impl;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.validation.Violations;
import com.openpojo.validation.internal.Affirm;
import com.openpojo.validation.test.Tester;

/**
 * This Rule ensures that all Fields are initialized to null.<br>
 * This rule ignores fields that are marked as final or primitive types since neither can be initialized to null.<br>
 * Fields marked with {@link BusinessKey} are left alone too.<br>
 *
 * @author oshoukry
 */
public class DefaultValuesNullTester implements Tester {

  public void run(final PojoClass pojoClass) {
    Violations.run(this, pojoClass);
  }

  public void run(final PojoClass pojoClass, final Violations violations) {
    RandomSource.reseed(pojoClass.getClazz());
    final Object classInstance = InstanceFactory.getLeastCompleteInstance(pojoClass);

    for (final PojoField fieldEntry : pojoClass.getPojoFields()) {
      if (!fieldEntry.isPrimitive() && !fieldEntry.isFinal() && fieldEntry.getAnnotation(BusinessKey.class) == null) {
        try {
          Affirm.affirmNull(String.format("Expected null value for for field=[%s]", fieldEntry),
              fieldEntry.get(classInstance));
        } catch (AssertionError failure) {
          violations.add(failure);
        }
      }
    }
  }

}
