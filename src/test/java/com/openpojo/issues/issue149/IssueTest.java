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

package com.openpojo.issues.issue149;

import java.time.LocalDate;

import com.openpojo.issues.issue149.sample.AClassWithJavaTimeFields;
import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;

/**
 * #149 and #131: InaccessibleObjectException on JDK 16+ for a POJO with java.time fields.
 */
public class IssueTest {

  @Test
  public void shouldWrapAJdkClassWhosePackageIsNotOpen() {
    PojoClass localDate = getPojoClass(LocalDate.class);
    Assert.assertFalse(localDate.getPojoFields().isEmpty());
  }

  @Test
  public void shouldTestGettersAndSettersOfJavaTimeFields() {
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new SetterMustExistRule())
        .with(new GetterTester())
        .with(new SetterTester())
        .build();
    validator.validate(getPojoClass(AClassWithJavaTimeFields.class));
  }
}
