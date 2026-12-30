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

import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.violations.sample.ObjectGetterOverArrayField;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;

public class GetterTesterObjectGetterOverArrayFieldTest {

  @Test
  public void objectGetterOverArrayFieldFailsWithAssertionErrorAndReportsEveryBrokenGetter() {
    try {
      new GetterTester().run(PojoClassFactory.getPojoClass(ObjectGetterOverArrayField.class));
      Assert.fail("GetterTester should have failed");
    } catch (IllegalArgumentException failure) {
      Assert.fail("GetterTester should not throw " + failure);
    } catch (AssertionError failure) {
      String report = failure.getMessage();
      assertThat(report, startsWith("2 violations in 1 class:"));
      assertThat(report, containsString("Getter returned non equal value for field=["));
      assertThat(report, containsString(ObjectGetterOverArrayField.class.getName() + ".a,"));
      assertThat(report, containsString(ObjectGetterOverArrayField.class.getName() + ".c,"));
      assertThat(report, not(containsString("Argument is not an array")));
    }
  }
}