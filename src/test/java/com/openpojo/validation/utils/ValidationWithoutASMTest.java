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

import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;

import com.openpojo.reflection.internal.bytecode.asm.ASMDetector;
import com.openpojo.reflection.internal.bytecode.sample.ACompleteAbstractClass;
import com.openpojo.validation.utils.sample.ANamedValueWithASkippedAbstractField;
import com.openpojo.validation.utils.sample.ANamedWithAConstantFinalField;
import com.openpojo.validation.utils.sample.ANamedWithAFinalFieldWithoutGetter;
import com.openpojo.validation.utils.sample.ANamedWithASkippedAbstractField;
import com.openpojo.validation.utils.sample.ANamedWithAnAbstractConvenienceArgument;
import com.openpojo.validation.utils.sample.APersonHolder;
import com.openpojo.validation.utils.sample.ASerializableOwner;
import com.openpojo.validation.utils.sample.AnAbstractPerson;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Runs OpenPojo in a class loader that has no ASM, the way a project without {@code org.ow2.asm:asm} on its test
 * classpath does, and checks that testing an abstract class fails rather than passing with a warning.
 */
public class ValidationWithoutASMTest {
  private static final String GETTER_TESTER = "com.openpojo.validation.test.impl.GetterTester";
  private static final String SERIALIZABLE_TESTER = "com.openpojo.validation.test.impl.SerializableTester";
  private static final String EQUALS_TESTER = "com.openpojo.validation.test.impl.EqualsAndHashCodeTester";

  @Test
  public void testingAnAbstractClassWithoutASMFailsNamingTheClassAndBothWaysOut() throws Exception {
    assertTestingWithoutASMFails(AnAbstractPerson.class);
  }

  @Test
  public void anAbstractConstructorArgumentWithoutASMFailsTheSameWay() throws Exception {
    // ACompleteAbstractClass takes a List of an abstract class: ASM is first needed for that argument, and the
    // refusal reaches the validator wrapped in a ReflectionException.
    assertTestingWithoutASMFails(ACompleteAbstractClass.class);
  }

  @Test
  public void aConcreteClassWithAnAbstractFieldWithoutASMFailsWithoutSuggestingFilterNonConcrete() throws Exception {
    String message = testWithoutASM(APersonHolder.class).getMessage();
    assertThat(message, containsString("[" + APersonHolder.class.getName() + "]"));
    assertThat(message, containsString("[" + AnAbstractPerson.class.getName() + "]"));
    assertThat(message, containsString("org.ow2.asm:asm"));
    assertThat(message, containsString("RandomFactory.addRandomGenerator"));
    assertThat(message, not(containsString("FilterNonConcrete")));
  }

  @Test
  public void serializableTesterFailsTooWhenItCannotBuildTheMostCompleteInstanceWithoutASM() throws Exception {
    String message = testWithoutASM(ASerializableOwner.class, SERIALIZABLE_TESTER).getMessage();
    assertThat(message, containsString("[" + ASerializableOwner.class.getName() + "]"));
    assertThat(message, containsString("[" + AnAbstractPerson.class.getName() + "]"));
    assertThat(message, containsString("org.ow2.asm:asm"));
  }

  @Test
  public void getterTesterFailsWhenItCannotBindAFinalAbstractFieldToItsConstructorWithoutASM() throws Exception {
    String message = testWithoutASM(ASerializableOwner.class, GETTER_TESTER).getMessage();
    assertThat(message, containsString("[" + ASerializableOwner.class.getName() + "]"));
    assertThat(message, containsString("[" + AnAbstractPerson.class.getName() + "]"));
    assertThat(message, containsString("org.ow2.asm:asm"));
  }

  @Test
  public void aFinalFieldBoundThroughAnotherConstructorIsTestedWithoutASM() throws Exception {
    Throwable failure = validateWithoutASM(ANamedWithAnAbstractConvenienceArgument.class, GETTER_TESTER);
    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void aFinalFieldWithoutAGetterDoesNotNeedASM() throws Exception {
    Throwable failure = validateWithoutASM(ANamedWithAFinalFieldWithoutGetter.class, GETTER_TESTER);
    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void aFinalFieldNoArgumentOfTheRefusedConstructorCouldFillDoesNotNeedASM() throws Exception {
    Throwable failure = validateWithoutASM(ANamedWithAConstantFinalField.class, GETTER_TESTER);
    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void aFinalFieldTheTesterSkipsDoesNotNeedASM() throws Exception {
    Throwable failure = validateWithoutASM(ANamedWithASkippedAbstractField.class, GETTER_TESTER, "person");
    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void aFinalFieldTheEqualsTesterSkipsDoesNotNeedASM() throws Exception {
    Throwable failure = validateWithoutASM(ANamedValueWithASkippedAbstractField.class, EQUALS_TESTER, "person");
    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  private static void assertTestingWithoutASMFails(Class<?> abstractClass) throws Exception {
    String message = testWithoutASM(abstractClass).getMessage();
    assertThat(message, containsString("[" + abstractClass.getName() + "]"));
    assertThat(message, containsString("org.ow2.asm:asm"));
    assertThat(message, containsString("FilterNonConcrete"));
  }

  private static Throwable testWithoutASM(Class<?> pojoClass) throws Exception {
    return testWithoutASM(pojoClass, GETTER_TESTER);
  }

  private static Throwable testWithoutASM(Class<?> pojoClass, String testerClassName) throws Exception {
    Throwable failure = validateWithoutASM(pojoClass, testerClassName);
    Assert.assertTrue("Expected an AssertionError, got " + failure, failure instanceof AssertionError);
    return failure;
  }

  private static Throwable validateWithoutASM(Class<?> pojoClass, String testerClassName, String... fieldsToSkip)
      throws Exception {
    URL openpojoClasses = ValidationHelper.class.getProtectionDomain().getCodeSource().getLocation();
    URL testClasses = pojoClass.getProtectionDomain().getCodeSource().getLocation();
    ClassLoader jdkOnly = ClassLoader.getSystemClassLoader().getParent();

    URLClassLoader withoutASM = new URLClassLoader(new URL[] { openpojoClasses, testClasses }, jdkOnly);
    Thread thread = Thread.currentThread();
    ClassLoader previous = thread.getContextClassLoader();
    thread.setContextClassLoader(withoutASM);
    try {
      assertASMIsNotVisible(withoutASM);
      return validate(withoutASM, pojoClass.getName(), testerClassName, fieldsToSkip);
    } finally {
      thread.setContextClassLoader(previous);
      withoutASM.close();
    }
  }

  private static void assertASMIsNotVisible(ClassLoader loader) {
    try {
      loader.loadClass(ASMDetector.ASM_CLASS_NAME);
      Assert.fail("ASM should not be visible to the isolated class loader");
    } catch (ClassNotFoundException expected) {
      // the isolated loader sees OpenPojo and the JDK only
    }
  }

  private static Throwable validate(ClassLoader loader, String className, String testerClassName, String[] fieldsToSkip)
      throws Exception {
    Class<?> testerType = loader.loadClass("com.openpojo.validation.test.Tester");
    Object testers = Array.newInstance(testerType, 1);
    Array.set(testers, 0, newTester(loader.loadClass(testerClassName), fieldsToSkip));

    Class<?> builderType = loader.loadClass("com.openpojo.validation.ValidatorBuilder");
    Object builder = builderType.getMethod("create").invoke(null);
    builder = builderType.getMethod("with", testers.getClass()).invoke(builder, testers);
    Object validator = builderType.getMethod("build").invoke(builder);

    Class<?> pojoClassType = loader.loadClass("com.openpojo.reflection.PojoClass");
    Object pojoClass = loader.loadClass("com.openpojo.reflection.impl.PojoClassFactory")
        .getMethod("getPojoClass", Class.class).invoke(null, loader.loadClass(className));

    Method validate = loader.loadClass("com.openpojo.validation.Validator").getMethod("validate", pojoClassType);
    try {
      validate.invoke(validator, pojoClass);
    } catch (InvocationTargetException thrown) {
      return thrown.getCause();
    }
    return null;
  }

  private static Object newTester(Class<?> testerType, String[] fieldsToSkip) throws Exception {
    if (fieldsToSkip.length == 0)
      return testerType.getConstructor().newInstance();
    return testerType.getConstructor(String[].class).newInstance((Object) fieldsToSkip);
  }
}
