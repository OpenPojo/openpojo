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

package com.openpojo.validation.rule.impl;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.validation.Violations;
import com.openpojo.validation.rule.Rule;

/**
 * This rule ensures that PojoClass declares at least one required {@link BusinessKey}.<br>
 * Required BusinessKey means either the required = true, or composite = true.
 *
 * @author oshoukry
 */
public class BusinessKeyMustExistRule implements Rule {

  public void evaluate(final PojoClass pojoClass) {
    Violations.evaluate(this, pojoClass);
  }

  public void evaluate(final PojoClass pojoClass, final Violations violations) {
    for (PojoClass declaring = pojoClass; declaring != null; declaring = declaring.getSuperClass())
      for (PojoField field : declaring.getPojoFieldsAnnotatedWith(BusinessKey.class)) {
        BusinessKey businessKey = field.getAnnotation(BusinessKey.class);
        if (businessKey.required() || businessKey.composite())
          return;
      }

    violations.add(String.format("[%s] doesn't declare any 'required' BusinessKeys!!", pojoClass.getClazz()));
  }
}
