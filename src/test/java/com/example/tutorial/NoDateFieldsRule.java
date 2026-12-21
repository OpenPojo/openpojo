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
package com.example.tutorial;

// --8<-- [start:class]
import java.util.Date;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.validation.Violations;
import com.openpojo.validation.rule.Rule;

public class NoDateFieldsRule implements Rule {
  @Override
  public void evaluate(PojoClass pojoClass) {
    Violations.evaluate(this, pojoClass); // a direct call reports every violation too
  }

  @Override
  public void evaluate(PojoClass pojoClass, Violations violations) {
    for (PojoField field : pojoClass.getPojoFields())
      if (Date.class.isAssignableFrom(field.getType()))
        violations.add("[" + field.getName() + "] is a java.util.Date; use java.time instead");
  }
}
// --8<-- [end:class]
