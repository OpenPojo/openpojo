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

package com.openpojo.validation.rule.impl;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.validation.Violations;
import com.openpojo.validation.rule.Rule;

/**
 * Fails a class that has a field OpenPojo cannot reach.
 * <p>
 * Since JDK 16, strong encapsulation refuses access to fields in packages their module does not open, and OpenPojo
 * warns about each such field. Rules still run, and a tester that reads or writes the field fails. Add this rule to
 * fail the build in place of the warning, also when only rules run or no tester needs the field.
 *
 * @author oshoukry
 */
public final class NoInaccessibleFieldsRule implements Rule {

  public void evaluate(final PojoClass pojoClass) {
    Violations.evaluate(this, pojoClass);
  }

  public void evaluate(final PojoClass pojoClass, final Violations violations) {
    for (PojoField field : pojoClass.getPojoFields()) {
      if (!field.isAccessible())
        violations.add(Accessibility.inaccessibleMessage(pojoClass.getName() + "." + field.getName(),
            pojoClass.getClazz()));
    }
  }
}
