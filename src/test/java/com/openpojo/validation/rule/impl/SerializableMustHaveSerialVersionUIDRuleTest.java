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

import com.openpojo.validation.CommonCode;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.sampleclasses.*;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class SerializableMustHaveSerialVersionUIDRuleTest {
  private Class<?>[] failClasses = new Class<?>[] {
      SerializableMustHaveSerialVersionUIDDoesntClass.class,
      SerializableMustHaveSerialVersionUIDInvalidCaseClass.class,
      SerializableMustHaveSerialVersionUIDNotFinalClass.class,
      SerializableMustHaveSerialVersionUIDNotStaticClass.class,
      SerializableMustHaveSerialVersionUIDNotlongClass.class
  };
  private Class<?>[] passClasses = new Class<?>[] {
      SerializableMustHaveSerialVersionUIDDoesClass.class,
      SerializableMustHaveSerialVersionUIDNotSerializableClass.class,
      SerializableInterface.class
  };
  private Rule rule = new SerializableMustHaveSerialVersionUIDRule();

  @Test
  public void testEvaluate() {
    CommonCode.shouldPassRuleValidation(rule, passClasses);
    CommonCode.shouldFailRuleValidation(rule, failClasses);
  }

  @Test
  public void anEnumIsLeftAlone() {
    CommonCode.shouldPassRuleValidation(rule, APlainEnum.class);
  }

  @Test
  public void anEnumWhoseConstantsHaveBodiesIsLeftAloneAndSoIsTheClassOfEachConstant() {
    Assert.assertNotSame(AnEnumWithBodies.class, AnEnumWithBodies.FIRST.getClass());
    CommonCode.shouldPassRuleValidation(rule, AnEnumWithBodies.class, AnEnumWithBodies.FIRST.getClass(),
        AnEnumWithBodies.SECOND.getClass());
  }

  @Test
  public void anEnumIsLeftAloneWhateverFormItsOwnFieldHas() {
    CommonCode.shouldPassRuleValidation(rule, AnEnumWithAnIntField.class);
  }

  private enum APlainEnum {
    FIRST, SECOND
  }

  private enum AnEnumWithBodies {
    FIRST {
      @Override
      int rank() {
        return 1;
      }
    },
    SECOND {
      @Override
      int rank() {
        return 2;
      }
    };

    abstract int rank();
  }

  private enum AnEnumWithAnIntField {
    ONLY;

    @SuppressWarnings("unused")
    private static final int serialVersionUID = 7;
  }

}
