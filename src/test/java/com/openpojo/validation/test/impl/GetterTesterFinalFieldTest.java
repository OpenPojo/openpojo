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

import com.openpojo.reflection.construct.sampleclasses.AChildHidingItsParentsName;
import com.openpojo.reflection.construct.sampleclasses.FinalFieldsWatchedForWrites;
import com.openpojo.validation.test.impl.sampleclasses.FinalFields_GetterOfAFieldNoArgumentReaches;
import com.openpojo.validation.test.impl.sampleclasses.FinalFields_GetterReturnsWrongField;
import com.openpojo.validation.test.impl.sampleclasses.FinalFields_GettersMatchConstructor;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class GetterTesterFinalFieldTest {

  @Test
  public void shouldPassWhenFinalGettersReturnTheConstructorArguments() {
    new GetterTester().run(getPojoClass(FinalFields_GettersMatchConstructor.class));
  }

  @Test
  public void shouldTestAFieldHidingItsParentsAgainstItsOwnArgument() {
    new GetterTester().run(getPojoClass(AChildHidingItsParentsName.class));
  }

  @Test
  public void shouldFailWhenAFinalGetterReturnsAnotherConstructorArgument() {
    try {
      new GetterTester().run(getPojoClass(FinalFields_GetterReturnsWrongField.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage().contains("first"), is(true));
      return;
    }
    Assert.fail("GetterTester did not catch getFirst() returning the second constructor argument");
  }

  @Test
  public void shouldFailWhenTheGetterOfAFinalFieldNoArgumentReachesReturnsAnotherValue() {
    try {
      new GetterTester().run(getPojoClass(FinalFields_GetterOfAFieldNoArgumentReaches.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage().contains("created"), is(true));
      return;
    }
    Assert.fail("GetterTester did not catch getCreated() returning another value than its field's");
  }

  @Test
  public void shouldNotWriteFinalFields() {
    FinalFieldsWatchedForWrites.reset();
    new GetterTester().run(getPojoClass(FinalFieldsWatchedForWrites.class));

    assertThat(FinalFieldsWatchedForWrites.instancesWrittenAfterConstruction(), is(0));
  }
}
