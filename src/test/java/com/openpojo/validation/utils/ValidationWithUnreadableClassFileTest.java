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

package com.openpojo.validation.utils;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.utils.classfile.ClassFileVersionLoader;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.utils.sample.ABrokenValueWithAnAbstractArgument;
import com.openpojo.validation.utils.sample.ANamedValueWithASkippedAbstractField;
import com.openpojo.validation.utils.sample.ANamedWithAnAbstractConvenienceArgument;
import com.openpojo.validation.utils.sample.APersonHolder;
import com.openpojo.validation.utils.sample.AnAbstractPerson;
import com.openpojo.validation.utils.sample.AnAddress;
import com.openpojo.validation.utils.sample.AnAddressHolder;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Validates classes whose abstract type ASM cannot open, because its class file says it is of a Java release newer
 * than any ASM reads: the way a project meets an ASM older than its class files. A check that needs the generated
 * subclass fails, as it does without ASM, instead of being passed over.
 */
public class ValidationWithUnreadableClassFileTest {
  private static final int NEWER_THAN_ASM_READS = 99;
  private static final String CANNOT_OPEN = "Cannot open [class " + AnAbstractPerson.class.getName() + "] with ASM [";
  private static final String WHAT_ASM_SAID = "java.lang.IllegalArgumentException: Unsupported class file ";

  @Test
  public void aBrokenValueFailsWhenItsFinalFieldsCannotBeVaried() throws Exception {
    String message = failureOf(ABrokenValueWithAnAbstractArgument.class, new EqualsAndHashCodeTester());

    assertThat(message, containsString("Testers could not run on [" + ABrokenValueWithAnAbstractArgument.class.getName()
        + "]. " + CANNOT_OPEN));
    assertThat(message, containsString(WHAT_ASM_SAID));
    assertThat(message, containsString("RandomFactory.addRandomGenerator"));
    assertThat(message, not(containsString("FilterNonConcrete")));
  }

  @Test
  public void theBrokenValueFailsOnItsHashCodeWhenASMOpensTheClassFile() throws Exception {
    Throwable failure = validate(52, ABrokenValueWithAnAbstractArgument.class, new EqualsAndHashCodeTester());

    Assert.assertNotNull("The broken value passed", failure);
    assertThat(failure.getMessage(), containsString("hashCode() changed with field [name], which equals() ignores"));
  }

  @Test
  public void anAbstractClassFailsSuggestingFilterNonConcrete() throws Exception {
    String message = failureOf(AnAbstractPerson.class, new GetterTester(), new SetterTester());

    assertThat(message, containsString("Testers could not run on [" + AnAbstractPerson.class.getName() + "]. "
        + CANNOT_OPEN));
    assertThat(message, containsString(WHAT_ASM_SAID));
    assertThat(message, containsString("FilterNonConcrete"));
  }

  @Test
  public void anAbstractClassWithoutAClassFileFailsNamingIt() throws Exception {
    Throwable failure = validate(ClassFileVersionLoader.NO_CLASS_FILE, AnAbstractPerson.class, new GetterTester());

    Assert.assertTrue("Expected an AssertionError, got " + failure, failure instanceof AssertionError);
    assertThat(failure.getMessage(), containsString("Testers could not run on [" + AnAbstractPerson.class.getName()
        + "]. " + CANNOT_OPEN));
    assertThat(failure.getMessage(), containsString("]: java.io.IOException: No class file found. To skip it instead,"
        + " leave abstract classes out with FilterNonConcrete."));
  }

  @Test
  public void aRandomValueOfAnAbstractClassASMCannotOpenIsRefusedWithAnASMReadException() throws Exception {
    Class<?> copy = new ClassFileVersionLoader(NEWER_THAN_ASM_READS, AnAbstractPerson.class)
        .copyOf(AnAbstractPerson.class);

    try {
      RandomFactory.getRandomValue(copy);
    } catch (ASMReadException expected) {
      assertThat(expected.getMessage(), containsString(CANNOT_OPEN));
      return;
    }
    Assert.fail("A subclass was generated for a class ASM cannot open");
  }

  @Test
  public void aConcreteClassWithAnAbstractFieldFailsSuggestingARandomGenerator() throws Exception {
    String message = failureOf(APersonHolder.class, new GetterTester(), new SetterTester());

    assertThat(message, containsString("Testers could not run on [" + APersonHolder.class.getName() + "]. "
        + CANNOT_OPEN));
    assertThat(message, containsString("RandomFactory.addRandomGenerator"));
  }

  @Test
  public void aFieldTypeTheBytecodeCheckCannotReadFailsNamingTheAccessorAndBothWaysOut() throws Exception {
    Class<?> copy = new ClassFileVersionLoader(NEWER_THAN_ASM_READS, AnAddress.class).copyOf(AnAddressHolder.class);

    try {
      ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).withAccessorsCheckedByBytecode()
          .withSeed(42L).build().validate(PojoClassFactory.getPojoClass(copy));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Testers could not run on [" + AnAddressHolder.class.getName()
          + "]. Cannot read the bytecode of [" + AnAddress.class.getName() + "."));
      assertThat(expected.getMessage(), containsString("Street] to tell whether it is the "));
      assertThat(expected.getMessage(), containsString("Cannot open [class " + AnAddress.class.getName()
          + "] with ASM ["));
      assertThat(expected.getMessage(), containsString(", or validate without withAccessorsCheckedByBytecode()."
          + " To skip it instead, register a RandomGenerator for that type with RandomFactory.addRandomGenerator"));
      assertThat(expected.getMessage(), not(containsString("abstract")));
      return;
    }
    Assert.fail("A field type whose bytecode cannot be read passed the bytecode check");
  }

  @Test
  public void aFinalFieldBoundThroughAnotherConstructorIsTested() throws Exception {
    Throwable failure = validate(NEWER_THAN_ASM_READS, ANamedWithAnAbstractConvenienceArgument.class,
        new GetterTester());

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void aFinalFieldTheEqualsTesterSkipsDoesNotNeedTheClassFile() throws Exception {
    Throwable failure = validate(NEWER_THAN_ASM_READS, ANamedValueWithASkippedAbstractField.class,
        new EqualsAndHashCodeTester("person"));

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  private static String failureOf(Class<?> template, Tester... testers) throws Exception {
    Throwable failure = validate(NEWER_THAN_ASM_READS, template, testers);
    Assert.assertTrue("Expected an AssertionError, got " + failure, failure instanceof AssertionError);
    return failure.getMessage();
  }

  /**
   * Validates a copy of the class that is linked to a copy of AnAbstractPerson, whose class file is served with the
   * given version.
   */
  private static Throwable validate(int abstractTypesClassFileVersion, Class<?> template, Tester... testers)
      throws Exception {
    Class<?> copy = new ClassFileVersionLoader(abstractTypesClassFileVersion, AnAbstractPerson.class).copyOf(template);
    try {
      ValidatorBuilder.create().with(testers).withSeed(42L).build().validate(PojoClassFactory.getPojoClass(copy));
    } catch (AssertionError | RuntimeException failure) {
      return failure;
    }
    return null;
  }
}
