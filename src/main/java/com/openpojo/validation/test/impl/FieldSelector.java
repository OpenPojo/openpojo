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

package com.openpojo.validation.test.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;

/**
 * The fields of a class a tester checks: every field except those named to skip.
 */
final class FieldSelector {
  private final Class<?> tester;
  private final Set<String> fieldNamesToSkip;

  FieldSelector(Class<?> tester, String... fieldNamesToSkip) {
    this.tester = tester;
    this.fieldNamesToSkip = new HashSet<String>(Arrays.asList(fieldNamesToSkip));
  }

  boolean skips(PojoField field) {
    return fieldNamesToSkip.contains(field.getName());
  }

  List<PojoField> fieldsToTest(PojoClass pojoClass) {
    return fieldsToTest(pojoClass.getPojoFields());
  }

  List<PojoField> fieldsToTest(List<PojoField> fields) {
    List<PojoField> fieldsToTest = new ArrayList<PojoField>();
    for (PojoField field : fields) {
      if (fieldNamesToSkip.contains(field.getName()))
        LoggerFactory.getLogger(tester).debug("Field [{0}] is in the skip list, skipping", field);
      else
        fieldsToTest.add(field);
    }
    return fieldsToTest;
  }
}
