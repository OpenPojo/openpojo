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

package com.openpojo.validation.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.utils.sample.AnAbstractPerson;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

public class ValidationHelperTest {
  private static final String ASM_REFUSAL = "Cannot generate a subclass of [some.AbstractClass]: ASM is not on the classpath";

  @Before
  public void setup() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
  }

  @Test
  public void testIsStaticFinal() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(StaticFinalData.class);
    List<PojoField> pojoFields = pojoClass.getPojoFields();
    Assert.assertEquals(4, pojoFields.size());
    for (PojoField fieldEntry : pojoFields) {
      if (fieldEntry.getName().equals("staticAndNotFinal")) {
        Assert.assertTrue("Static and not Final test failed!!",
            fieldEntry.isStatic()
                && !fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("notStaticAndNotFinal")) {
        Assert.assertTrue("Not static OR final test failed!!",
            !fieldEntry.isStatic()
                && !fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("STATIC_AND_FINAL")) {
        Assert.assertTrue("Static AND Final test failed!!!",
            fieldEntry.isStatic()
                && fieldEntry.isFinal()
                && ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("finalAndNotStatic")) {
        Assert.assertTrue("Final and not Static test failed!!",
            !fieldEntry.isStatic()
                && fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
    }
  }

  @Test
  public void anAbstractClassWithoutUsableASMFailsSuggestingFilterNonConcrete() {
    String message = validateWithASMRefused(AnAbstractPerson.class);
    assertThat(message, containsString("[" + AnAbstractPerson.class.getName() + "]"));
    assertThat(message, containsString(ASM_REFUSAL));
    assertThat(message, containsString("FilterNonConcrete"));
  }

  @Test
  public void aConcreteClassWithoutUsableASMFailsSuggestingARandomGenerator() {
    String message = validateWithASMRefused(this.getClass());
    assertThat(message, containsString("[" + this.getClass().getName() + "]"));
    assertThat(message, containsString(ASM_REFUSAL));
    assertThat(message, containsString("RandomFactory.addRandomGenerator"));
    assertThat(message, not(containsString("FilterNonConcrete")));
  }

  @Test
  public void theWayToFixASMComesFromTheRefusalAlone() {
    String message = validateWithASMRefused(AnAbstractPerson.class);
    assertThat(message, not(containsString("9.x")));
    assertThat(message, not(containsString("org.ow2.asm")));
  }

  @Test
  public void whenASMIsUnusableTheOtherTestersSkipThatClassAndTheNextClassIsValidated() {
    final List<String> ran = new ArrayList<String>();
    Validator validator = ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            if (pojoClass.getClazz() == AnAbstractPerson.class)
              throw ReflectionException.getInstance("wrapped", ASMNotLoadedException.getInstance(ASM_REFUSAL));
            Assert.fail("the next class failed too");
          }
        }, new Tester() {
          public void run(PojoClass pojoClass) {
            ran.add(pojoClass.getClazz().getSimpleName());
          }
        }).build();

    try {
      validator.validate(Arrays.asList(PojoClassFactory.getPojoClass(AnAbstractPerson.class),
          PojoClassFactory.getPojoClass(StaticFinalData.class)));
      Assert.fail("Validation should fail when ASM is unusable");
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString(ASM_REFUSAL));
      assertThat(failure.getMessage(), containsString("the next class failed too"));
    }
    Assert.assertEquals(Collections.singletonList(StaticFinalData.class.getSimpleName()), ran);
  }

  private static String validateWithASMRefused(Class<?> clazz) {
    Validator validator = ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            throw ReflectionException.getInstance("wrapped", ASMNotLoadedException.getInstance(ASM_REFUSAL));
          }
        }).build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError failure) {
      return failure.getMessage();
    }
    throw new AssertionError("Validation should fail when ASM is unusable");
  }

  private static class StaticFinalData {

    @SuppressWarnings("unused")
    private static int staticAndNotFinal = 0;

    @SuppressWarnings("unused")
    private int notStaticAndNotFinal;

    @SuppressWarnings("unused")
    private static final int STATIC_AND_FINAL = 0;

    @SuppressWarnings("unused")
    private final int finalAndNotStatic = 0;
  }
}
