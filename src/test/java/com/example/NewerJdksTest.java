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

package com.example;

import com.example.newerjdks.FileTimeRandomGenerator;
import com.example.newerjdks.Upload;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.NoInaccessibleFieldsRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Test;

/**
 * The samples of docs/pages/guides/newer-jdks.md.
 */
public class NewerJdksTest {
  private final PojoClass pojoClass = PojoClassFactory.getPojoClass(Upload.class);

  @Test
  public void aGeneratorForATypeOpenPojoCannotMake() {
    // --8<-- [start:generator]
    ValidatorBuilder.create()
        .with(new GetterTester(), new SetterTester())
        .withRandomGenerator(new FileTimeRandomGenerator())
        .build()
        .validate(pojoClass);
    // --8<-- [end:generator]
  }

  @Test
  public void failOnFieldsThatAreOutOfReach() {
    // --8<-- [start:rule]
    ValidatorBuilder.create()
        .with(new NoInaccessibleFieldsRule())
        .build()
        .validate(pojoClass);
    // --8<-- [end:rule]
  }
}
