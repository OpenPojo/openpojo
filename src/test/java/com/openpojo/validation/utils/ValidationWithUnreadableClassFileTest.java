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
import com.openpojo.utils.classfile.ClassFileVersionLoader;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.utils.sample.ABrokenAbstractPerson;
import com.openpojo.validation.utils.sample.ABrokenValueWithAnAbstractArgument;
import com.openpojo.validation.utils.sample.APersonHolder;
import com.openpojo.validation.utils.sample.AnAbstractPerson;
import com.openpojo.validation.utils.sample.AnAddress;
import com.openpojo.validation.utils.sample.AnAddressHolder;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Validates classes whose abstract type ASM cannot open, because its class file says it is of a Java release newer
 * than any ASM reads, or because it has none: the way a project meets an ASM older than its class files, or a class
 * defined at run time. The subclass of an abstract class is generated without reading its class file, so those classes
 * are tested. Only the check of accessors by bytecode reads class files, and fails on one ASM cannot open.
 */
public class ValidationWithUnreadableClassFileTest {
  private static final int NEWER_THAN_ASM_READS = 99;
  private static final String BROKEN_HASH_CODE = "hashCode() changed with field [name], which equals() ignores";

  @Test
  public void aBrokenValueFailsOnItsHashCodeWhenASMCannotOpenItsAbstractArgument() throws Exception {
    Throwable failure = validate(NEWER_THAN_ASM_READS, ABrokenValueWithAnAbstractArgument.class,
        new EqualsAndHashCodeTester());

    Assert.assertTrue("Expected an AssertionError, got " + failure, failure instanceof AssertionError);
    assertThat(failure.getMessage(), containsString(BROKEN_HASH_CODE));
  }

  @Test
  public void aBrokenValueFailsOnItsHashCodeWhenItsAbstractArgumentHasNoClassFile() throws Exception {
    Throwable failure = validate(ClassFileVersionLoader.NO_CLASS_FILE, ABrokenValueWithAnAbstractArgument.class,
        new EqualsAndHashCodeTester());

    Assert.assertTrue("Expected an AssertionError, got " + failure, failure instanceof AssertionError);
    assertThat(failure.getMessage(), containsString(BROKEN_HASH_CODE));
  }

  @Test
  public void anAbstractClassIsTestedWhenASMCannotOpenItsClassFile() throws Exception {
    Throwable failure = validate(NEWER_THAN_ASM_READS, AnAbstractPerson.class, new GetterTester(), new SetterTester());

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void anAbstractClassWithoutAClassFileIsTested() throws Exception {
    Throwable failure = validate(ClassFileVersionLoader.NO_CLASS_FILE, AnAbstractPerson.class, new GetterTester(),
        new SetterTester());

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void aBrokenAbstractClassFailsOnItsGetterWhenASMCannotOpenItsClassFile() throws Exception {
    assertFailsOnItsGetter(NEWER_THAN_ASM_READS);
  }

  @Test
  public void aBrokenAbstractClassWithoutAClassFileFailsOnItsGetter() throws Exception {
    assertFailsOnItsGetter(ClassFileVersionLoader.NO_CLASS_FILE);
  }

  private static void assertFailsOnItsGetter(int classFileVersion) throws Exception {
    Class<?> copy = new ClassFileVersionLoader(classFileVersion, ABrokenAbstractPerson.class)
        .copyOf(ABrokenAbstractPerson.class);

    try {
      ValidatorBuilder.create().with(new GetterTester()).withSeed(42L).build()
          .validate(PojoClassFactory.getPojoClass(copy));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Getter returned non equal value for field=["));
      assertThat(expected.getMessage(), containsString(ABrokenAbstractPerson.class.getName()));
      return;
    }
    Assert.fail("An abstract class whose getter returns another value passed GetterTester");
  }

  @Test
  public void aRandomValueOfAnAbstractClassASMCannotOpenIsMade() throws Exception {
    Class<?> copy = new ClassFileVersionLoader(NEWER_THAN_ASM_READS, AnAbstractPerson.class)
        .copyOf(AnAbstractPerson.class);

    assertThat(RandomFactory.getRandomValue(copy), instanceOf(copy));
  }

  @Test
  public void aRandomValueOfAnAbstractClassWithoutAClassFileIsMade() throws Exception {
    Class<?> copy = new ClassFileVersionLoader(ClassFileVersionLoader.NO_CLASS_FILE, AnAbstractPerson.class)
        .copyOf(AnAbstractPerson.class);

    assertThat(RandomFactory.getRandomValue(copy), instanceOf(copy));
  }

  @Test
  public void aConcreteClassWithAnAbstractFieldIsTested() throws Exception {
    Throwable failure = validate(NEWER_THAN_ASM_READS, APersonHolder.class, new GetterTester(), new SetterTester());

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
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
