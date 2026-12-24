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

import com.openpojo.validation.CommonCode;
import com.openpojo.validation.test.impl.sampleclasses.copyconstructor.AHolderOfAValueWithAShorterCopyConstructor;
import com.openpojo.validation.test.impl.sampleclasses.copyconstructor.AValueWithAShorterCopyConstructor;
import org.junit.Test;

/**
 * A class whose copy constructor has the fewest parameters is made through its other constructor, so the testers
 * can make it, and can make a value for a field of its type.
 */
public class TestersOnAClassWithACopyConstructorTest {

  @Test
  public void theGetterAndSetterTestersPassAClassWhoseShortestConstructorIsACopyConstructor() {
    CommonCode.shouldPassTesterValidation(new GetterTester(), AValueWithAShorterCopyConstructor.class);
    CommonCode.shouldPassTesterValidation(new SetterTester(), AValueWithAShorterCopyConstructor.class);
  }

  @Test
  public void theGetterAndSetterTestersPassAClassWithAFieldOfSuchAType() {
    CommonCode.shouldPassTesterValidation(new GetterTester(), AHolderOfAValueWithAShorterCopyConstructor.class);
    CommonCode.shouldPassTesterValidation(new SetterTester(), AHolderOfAValueWithAShorterCopyConstructor.class);
  }
}
