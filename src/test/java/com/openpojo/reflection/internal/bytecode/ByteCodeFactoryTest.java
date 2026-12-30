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

package com.openpojo.reflection.internal.bytecode;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.bytecode.asm.ASMDetector;
import com.openpojo.reflection.internal.version.VersionFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.internal.bytecode.sample.*;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.construct.InstanceFactory.getInstance;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * @author oshoukry
 */
public class ByteCodeFactoryTest {

  @Test(expected = ReflectionException.class)
  public void shouldNotBeAbleToCreateInstance() {
    ByteCodeFactory byteCodeFactory = (ByteCodeFactory) getInstance(getPojoClass(ByteCodeFactory.class));
  }

  @Test
  public void givenNullShouldReturnNull() {
    Assert.assertNull(getSubClass((Class<?>) null));
  }

  @Test
  public void givenAnInterfaceShouldReturnNull() {
    Assert.assertNull(getSubClass(AnInterface.class));
  }

  @Test
  public void givenAnEnumShouldReturnNull() {
    Assert.assertNull(getSubClass(AnEnum.class));
  }

  @Test
  public void givenPrimitiveShouldReturnNull() {
    Assert.assertNull(getSubClass(int.class));
    Assert.assertNull(getSubClass(char.class));
    Assert.assertNull(getSubClass(float.class));
    Assert.assertNull(getSubClass(long.class));
    Assert.assertNull(getSubClass(short.class));
    Assert.assertNull(getSubClass(byte.class));
    Assert.assertNull(getSubClass(boolean.class));
    Assert.assertNull(getSubClass(double.class));
  }

  @Test
  public void givenAnArrayShouldReturnNull() {
    Assert.assertNull(getSubClass(int[].class));
  }

  @Test
  public void givenAnEmptyAbstractClassShouldReturnImplementationClass() {
    Class<?> clazz = AnAbstractClassWithNoMethods.class;
    Class<?> subClassPojoClass = getSubClass(clazz);
    assertNotNull(subClassPojoClass);
    assertIsSubclass(clazz, subClassPojoClass);
  }

  @Test
  public void givenAFinalClassShouldReturnNull() {
    Assert.assertNull(getSubClass(AFinalClass.class));
  }

  @Test
  public void givenAnAbstractClassWithAnAbstractMethodShouldReturnAnInstance() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(AnAbstractClassWithOneAbstraceMethod.class);
    Assert.assertEquals("Should have 1 constructor and 1 abstract method", 2, pojoClass.getPojoMethods().size());

    Class<?> subclass = getSubClass(pojoClass.getClazz());
    assertNotNull(subclass);
    assertIsSubclass(pojoClass.getClazz(), subclass);

  }

  @Test
  public void givenAnAbstractClassWithConstructorShouldConstruct() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(AnAbstractClassWithConstructor.class);
    Class<?> subClass = getSubClass(pojoClass.getClazz());

    assertIsConcreteAndConstructable(subClass);
  }

  @Test
  public void givenAnAbstractClassWithGenericConstructorShouldConstruct() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(AnAbstractClassWithGenericConstructor.class);
    Class<?> subClass = getSubClass(pojoClass.getClazz());

    assertIsConcreteAndConstructable(subClass);
  }

  @Test
  public void givenTheSameClassShouldReturnSameGeneratedClass() {
    Class<?> clazz = AnAbstractClassWithNoMethods.class;

    Class<?> subClass1 = getSubClass(clazz);
    assertIsSubclass(clazz, subClass1);

    Class<?> subClass2 = getSubClass(clazz);
    assertIsSubclass(clazz, subClass2);

    Assert.assertEquals("Should generate the same subclass", subClass1, subClass2);
  }

  @Test
  public void onlyValidConstructorsOverwritten() {
    Class<?> clazz = AnAbstractClassWithProtectedMethodBeforeConstructor.class;
    Class<?> subClass1 = getSubClass(clazz);

    Assert.assertNotNull(getInstance(PojoClassFactory.getPojoClass(subClass1)));
  }

  @Test
  public void endToEndTest() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(ACompleteAbstractClass.class);

    Validator pojoValidator = ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new SetterMustExistRule())
        .with(new GetterTester())
        .with(new SetterTester())
        .build();

    pojoValidator.validate(pojoClass);
  }

  @Test
  public void givenASMIsMissingShouldRefuseNamingTheClassAndTheArtifact() {
    ASMNotLoadedException refused = verifyASMRefuses(false, null);
    assertThat(refused.getMessage(), containsString("[" + ACompleteAbstractClass.class.getName() + "]"));
    assertThat(refused.getMessage(), containsString("Add org.ow2.asm:asm 9.0 or later, before 10,"));
  }

  @Test
  public void givenASMOlderThanNineShouldRefuseNamingTheVersionFound() {
    for (String version : new String[] { "5.0", "7.1", "8.0.1" }) {
      ASMNotLoadedException refused = verifyASMRefuses(true, version, false);
      assertThat(refused.getMessage(), containsString("[" + ACompleteAbstractClass.class.getName() + "]"));
      assertThat(refused.getMessage(), containsString("found [" + version + "]"));
      assertThat(refused.getMessage(), containsString("Replace it with org.ow2.asm:asm 9.0 or later, before 10"));
    }
  }

  @Test
  public void givenASMTenOrNewerShouldRefuse() {
    for (String version : new String[] { "10.0", "11.2" }) {
      assertThat(verifyASMRefuses(true, version, false).getMessage(), containsString("found [" + version + "]"));
    }
  }

  @Test
  public void givenASMWithAnUnreadableVersionAndNoASM9ApiShouldRefuse() {
    assertThat(verifyASMRefuses(true, null, false).getMessage(), containsString("found [an unreadable version]"));
  }

  @Test
  public void givenASMWithAnUnreadableVersionButAnASM9ApiShouldAccept() {
    ByteCodeFactory.verifyASM(ACompleteAbstractClass.class, true, VersionFactory.getVersion(null), true);
  }

  @Test
  public void givenAnyASMNineShouldAccept() {
    for (String version : new String[] { "9.0", "9.11.1", "9.12", "9.99.3" }) {
      ByteCodeFactory.verifyASM(ACompleteAbstractClass.class, true, VersionFactory.getVersion(version), true);
    }
  }

  @Test
  public void givenASM9ApiWithAnOSGiBuildStampInTheManifestShouldAccept() {
    ByteCodeFactory.verifyASM(ACompleteAbstractClass.class, true,
        VersionFactory.getVersion("9.4.0.v20230326-1242"), true);
  }

  @Test
  public void givenASM9ApiWhenManifestNamesAnotherVersionShouldAccept() {
    ByteCodeFactory.verifyASM(ACompleteAbstractClass.class, true, VersionFactory.getVersion("2.3.1"), true);
  }

  @Test
  public void theASMOnTheTestClasspathIsAccepted() {
    ASMDetector detector = ASMDetector.getInstance();
    ByteCodeFactory.verifyASM(ACompleteAbstractClass.class, detector.isASMLoaded(), detector.getVersion(),
        detector.isASM9());
  }

  private ASMNotLoadedException verifyASMRefuses(boolean loaded, String version) {
    return verifyASMRefuses(loaded, version, true);
  }

  private ASMNotLoadedException verifyASMRefuses(boolean loaded, String version, boolean asmIsASM9) {
    try {
      ByteCodeFactory.verifyASM(ACompleteAbstractClass.class, loaded, VersionFactory.getVersion(version), asmIsASM9);
    } catch (ASMNotLoadedException refused) {
      return refused;
    }
    throw new AssertionError("ASM " + version + " (loaded=" + loaded + ") should have been refused");
  }

  private void assertIsConcreteAndConstructable(Class<?> subClass) {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(subClass);
    Assert.assertTrue("Should be a concrete class", pojoClass.isConcrete());
    Object instance = RandomFactory.getRandomValue(subClass);
    assertNotNull(instance);
  }

  private void assertIsSubclass(Class<?> expected, Class<?> subClass) {
    Assert.assertEquals("Should have returned a sub-class", expected, subClass.getSuperclass());
  }

  private void assertNotNull(Object instance) {
    Assert.assertNotNull("Should have returned an instance", instance);
  }

  private Class<?> getSubClass(Class<?> clazz) {
    return ByteCodeFactory.getSubClass(clazz);
  }

  private PojoClass getPojoClass(Class<?> clazz) {
    return PojoClassFactory.getPojoClass(clazz);
  }
}
