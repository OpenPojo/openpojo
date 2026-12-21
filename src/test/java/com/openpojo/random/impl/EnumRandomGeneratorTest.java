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

package com.openpojo.random.impl;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.internal.util.SomeEnum;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class EnumRandomGeneratorTest {

  @Test
  public void shouldDeclareRandomTypeAsEnum() {
    Affirm.affirmEquals("New types added / removed?", 1, EnumRandomGenerator.getInstance().getTypes().size());
    Affirm.affirmContains("Declared type must be Enum.class", Enum.class, EnumRandomGenerator.getInstance().getTypes());
  }

  @Test
  public void shouldGenerateRandomEnum() {
    CommonCode.testDoGenerateForClass(EnumRandomGenerator.getInstance(), Enum.class);
  }

  @Test
  @SuppressWarnings("ConstantConditions")
  public void endToEndTest() {
    Enum someEnum = RandomFactory.getRandomValue(Enum.class);
    Affirm.affirmNotNull("Should generate Enum", someEnum);
    Affirm.affirmTrue("Should use SomeEnum when generating", someEnum.getClass() == SomeEnum.class);
  }
}
