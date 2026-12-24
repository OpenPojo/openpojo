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

package com.openpojo.reflection.internal.bytecode.asm;

import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.ProtectionDomain;
import java.util.AbstractList;
import java.util.Arrays;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.bytecode.ByteCodeFactory;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractGreeter;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractNamed;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import org.junit.Assume;
import org.junit.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.fail;

public class SubClassDefinerTest {
  private static final String LOOKUP_LINKS = "Lookup.defineClass links the class it defines from Java 15";
  private static final String NON_PUBLIC_ABSTRACT_NAMED = AnAbstractNamed.class.getPackage().getName()
      + ".ANonPublicAbstractNamed";

  @Test
  public void throughTheClassLoaderTheSubclassIsDefinedInItsParentsPackage() throws Exception {
    Assume.assumeTrue("java.lang is not open to OpenPojo", isOpenToOpenPojo(ClassLoader.class.getDeclaredMethod(
        "defineClass", String.class, byte[].class, int.class, int.class, ProtectionDomain.class)));
    Class<?> parent = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(NON_PUBLIC_ABSTRACT_NAMED);

    assertDefinedInItsParentsPackage(SubClassDefiner.throughClassLoader(parent), parent);
  }

  @Test
  public void throughALookupTheSubclassIsDefinedInItsParentsPackage() throws Exception {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 9);
    Class<?> parent = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(NON_PUBLIC_ABSTRACT_NAMED);

    assertDefinedInItsParentsPackage(SubClassDefiner.throughLookup(parent), parent);
  }

  @Test
  public void aPackageItsModuleDoesNotOpenSendsTheSubclassToAChildLoaderAndNamesTheFlag() throws Exception {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 11);
    Class<?> inAPackageNewerThanJava8 = Class.forName("java.net.http.HttpClient");

    SubClassDefiner definer = SubClassDefiner.throughLookup(inAPackageNewerThanJava8);

    assertThat(definer.isInParentPackage(), is(false));
    assertThat(definer.whyOutsideParentPackage(),
        containsString("--add-opens java.net.http/java.net.http=ALL-UNNAMED"));
  }

  @Test
  public void aModuleThatDoesNotReadOpenPojoSendsTheSubclassToAChildLoaderAndNamesTheFlag() throws Exception {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 9);
    Assume.assumeTrue("java.util is not open to OpenPojo",
        isOpenToOpenPojo(AbstractList.class.getDeclaredField("modCount")));

    SubClassDefiner definer = SubClassDefiner.throughLookup(AbstractList.class);

    assertThat(definer.isInParentPackage(), is(false));
    assertThat(definer.whyOutsideParentPackage(), containsString("--add-reads java.base=ALL-UNNAMED"));
  }

  @Test
  public void aLoaderWithAnotherCopyOfOpenPojoIsNamedAsSuch() throws Exception {
    Class<?> parent = withItsOwnOpenPojo().loadClass(AnAbstractNamed.class.getName());

    SubClassDefiner definer = SubClassDefiner.forParent(parent,
        parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX);

    assertThat(definer.whyOutsideParentPackage(), containsString("another copy of OpenPojo"));
  }

  @Test
  public void aChildLoaderGivesTheSubclassThisOpenPojoWhenItsParentHasAnotherCopy() throws Exception {
    SubClassLoader subClassLoader = new SubClassLoader(withItsOwnOpenPojo());

    assertThat(subClassLoader.loadClass(RandomFactory.class.getName()), sameInstance((Object) RandomFactory.class));
    assertThat(subClassLoader.loadClass(BusinessIdentity.class.getName()),
        sameInstance((Object) BusinessIdentity.class));
  }

  @Test
  public void inAChildLoaderTheSubclassSeesItsParentsLoader() throws Exception {
    Class<?> parent = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(AnAbstractNamed.class.getName());
    SubClassDefiner definer = SubClassDefiner.inChildLoader(parent, "a reason");

    Class<?> subClass = define(definer, parent);

    assertThat(definer.isInParentPackage(), is(false));
    assertThat(definer.whyOutsideParentPackage(), is("a reason"));
    assertThat(subClass.getClassLoader(), instanceOf(SubClassLoader.class));
    assertThat(subClass.getClassLoader().getParent(), sameInstance(parent.getClassLoader()));
    assertThat(subClass.getMethod("getName").invoke(subClass.getConstructor().newInstance()), notNullValue());
  }

  @Test
  public void theClassesOfOneLoaderShareAChildLoader() throws Exception {
    ChildFirstClassLoader loader = new ChildFirstClassLoader(AnAbstractNamed.class);
    Class<?> named = loader.loadClass(AnAbstractNamed.class.getName());
    Class<?> greeter = loader.loadClass(AnAbstractGreeter.class.getName());

    Class<?> namedSubClass = define(SubClassDefiner.inChildLoader(named, "a reason"), named);
    Class<?> greeterSubClass = define(SubClassDefiner.inChildLoader(greeter, "a reason"), greeter);

    assertThat(namedSubClass.getClassLoader(), sameInstance(greeterSubClass.getClassLoader()));
  }

  @Test
  public void theSubclassHasJava8sClassFileVersion() {
    byte[] byteCode = subClassByteCode(SubClassDefiner.forParent(AnAbstractNamed.class,
        AnAbstractNamed.class.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX), AnAbstractNamed.class);

    assertThat((byteCode[6] << 8) | byteCode[7], is(52));
  }

  @Test
  public void aSubclassNamedOutsideItsParentsPackageGoesInAChildLoader() {
    SubClassDefiner definer = SubClassDefiner.forParent(AnAbstractNamed.class, "AClassInTheDefaultPackage");

    assertThat(definer.isInParentPackage(), is(false));
    assertThat(definer.whyOutsideParentPackage(), containsString("AClassInTheDefaultPackage"));
  }

  @Test
  public void aSubclassOfAClassOnTheClassPathIsDefinedInItsParentsPackage() {
    SubClassDefiner definer = SubClassDefiner.forParent(AnAbstractNamed.class,
        AnAbstractNamed.class.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX);

    assertThat(definer.isInParentPackage(), is(true));
    assertThat(definer.whyOutsideParentPackage(), nullValue());
  }

  @Test
  public void aChildLoaderFindsOpenPojoWhenItsParentCannot() throws Exception {
    ClassLoader isolated = new IsolatedClassLoader();

    SubClassLoader subClassLoader = new SubClassLoader(isolated);

    assertThat(subClassLoader.loadClass(RandomFactory.class.getName()), sameInstance((Object) RandomFactory.class));
    assertThat(subClassLoader.loadClass(AnAbstractNamed.class.getName()).getClassLoader(), sameInstance(isolated));
  }

  /**
   * From Java 15 a lookup links the class it defines, and a class that fails to link stays in its loader.
   */
  @Test
  public void aSubclassThatFailedToLinkIsReportedAgainInsteadOfAsADuplicateDefinition() throws Exception {
    Assume.assumeTrue(LOOKUP_LINKS, JavaRuntime.featureVersion() >= 15);
    Class<?> parent = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(AnAbstractNamed.class.getName());
    String name = parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX;
    byte[] unverifiable = unverifiableSubClass(parent, name);

    Throwable first = defineFailure(SubClassDefiner.throughLookup(parent), name, unverifiable);
    Throwable second = defineFailure(SubClassDefiner.throughLookup(parent), name, unverifiable);

    assertThat(first, instanceOf(VerifyError.class));
    assertThat(second, instanceOf(ReflectionException.class));
    assertThat(second.getMessage(), containsString(name));
    assertThat(second.getMessage(), containsString(first.toString()));
    assertThat(second.getMessage(), not(containsString("duplicate")));
  }

  @Test
  public void aFailureToLinkIsRememberedForItsOwnLoaderOnly() throws Exception {
    Assume.assumeTrue(LOOKUP_LINKS, JavaRuntime.featureVersion() >= 15);
    Class<?> parent = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(AnAbstractNamed.class.getName());
    Class<?> sameNameElsewhere =
        new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(AnAbstractNamed.class.getName());
    String name = parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX;
    defineFailure(SubClassDefiner.throughLookup(parent), name, unverifiableSubClass(parent, name));

    Throwable elsewhere = defineFailure(SubClassDefiner.throughLookup(sameNameElsewhere), name,
        unverifiableSubClass(sameNameElsewhere, name));

    assertThat(elsewhere, instanceOf(VerifyError.class));
  }

  @Test
  public void aSubclassTheLoaderDidNotKeepCanBeDefinedAgain() throws Exception {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 9);
    Class<?> parent = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(AnAbstractNamed.class.getName());
    String name = parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX;
    SubClassDefiner definer = SubClassDefiner.throughLookup(parent);
    byte[] byteCode = subClassByteCode(definer, parent);

    Throwable truncated = defineFailure(definer, name, Arrays.copyOf(byteCode, byteCode.length - 1));

    assertThat(truncated, instanceOf(ClassFormatError.class));
    assertThat(definer.define(name, byteCode).getSuperclass(), sameInstance((Object) parent));
  }

  @Test
  public void aSubclassAlreadyDefinedIsReportedAsADuplicateEveryTime() throws Exception {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 9);
    Class<?> parent = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(AnAbstractNamed.class.getName());
    String name = parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX;
    SubClassDefiner definer = SubClassDefiner.throughLookup(parent);
    byte[] byteCode = subClassByteCode(definer, parent);
    definer.define(name, byteCode);

    Throwable second = defineFailure(definer, name, byteCode);
    Throwable third = defineFailure(definer, name, byteCode);

    assertThat(second.getClass(), sameInstance((Object) LinkageError.class));
    assertThat(third.getClass(), sameInstance((Object) LinkageError.class));
    assertThat(third.getMessage(), containsString("duplicate"));
  }

  /**
   * Looking a class up through a loader that asks its parent makes the loader hold the parent's class of that name.
   */
  @Test
  public void aFailureThatLeftNoClassDoesNotLookTheClassUpInTheParentLoader() throws Exception {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 9);
    String name = AnAbstractNamed.class.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX;
    assertThat(ByteCodeFactory.getSubClass(AnAbstractNamed.class).getName(), is(name));
    Class<?> parent = new ChildFirstThenParentClassLoader(AnAbstractNamed.class)
        .loadClass(AnAbstractNamed.class.getName());
    SubClassDefiner definer = SubClassDefiner.throughLookup(parent);
    byte[] byteCode = subClassByteCode(definer, parent);
    defineFailure(definer, name, Arrays.copyOf(byteCode, byteCode.length - 1));

    Class<?> subClass = definer.define(name, byteCode);

    assertThat(subClass.getSuperclass(), sameInstance((Object) parent));
  }

  /**
   * Loads the classes of one package itself, and asks its parent for those it does not have.
   */
  private static final class ChildFirstThenParentClassLoader extends ChildFirstClassLoader {
    private ChildFirstThenParentClassLoader(Class<?> fromPackageOf) {
      super(fromPackageOf);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
      try {
        return super.loadClass(name, resolve);
      } catch (ClassNotFoundException notInThisLoader) {
        return getParent().loadClass(name);
      }
    }
  }

  /**
   * @return a subclass whose constructor loads its this as an int, which the verifier refuses.
   */
  private static byte[] unverifiableSubClass(Class<?> parent, String name) {
    String parentName = Type.getInternalName(parent);
    ClassWriter classWriter = new ClassWriter(ClassWriter.COMPUTE_MAXS);
    classWriter.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, name.replace('.', '/'), null, parentName,
        null);
    MethodVisitor constructor = classWriter.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
    constructor.visitCode();
    constructor.visitVarInsn(Opcodes.ALOAD, 0);
    constructor.visitMethodInsn(Opcodes.INVOKESPECIAL, parentName, "<init>", "()V", false);
    constructor.visitVarInsn(Opcodes.ILOAD, 0);
    constructor.visitInsn(Opcodes.POP);
    constructor.visitInsn(Opcodes.RETURN);
    constructor.visitMaxs(0, 0);
    constructor.visitEnd();
    classWriter.visitEnd();
    return classWriter.toByteArray();
  }

  private static Throwable defineFailure(SubClassDefiner definer, String name, byte[] byteCode) {
    try {
      definer.define(name, byteCode);
    } catch (Throwable failure) {
      return failure;
    }
    fail("Expected defining [" + name + "] to fail");
    return null;
  }

  /**
   * The build opens java.lang and java.util to the tests; a run without those flags skips what needs them.
   */
  private static boolean isOpenToOpenPojo(AccessibleObject member) {
    return Accessibility.trySetAccessible(member);
  }

  private static ClassLoader withItsOwnOpenPojo() {
    URL[] openPojoAndTestClasses = { RandomFactory.class.getProtectionDomain().getCodeSource().getLocation(),
        AnAbstractNamed.class.getProtectionDomain().getCodeSource().getLocation() };
    return new URLClassLoader(openPojoAndTestClasses, ClassLoader.getSystemClassLoader().getParent());
  }

  private static void assertDefinedInItsParentsPackage(SubClassDefiner definer, Class<?> parent) throws Exception {
    assertThat(definer.isInParentPackage(), is(true));

    Class<?> subClass = define(definer, parent);

    assertThat(subClass.getClassLoader(), sameInstance(parent.getClassLoader()));
    assertThat(subClass.getPackage().getName(), is(parent.getPackage().getName()));
    Object instance = subClass.getConstructor().newInstance();
    assertThat(invoke(instance, "callPackagePrivate"), notNullValue());
  }

  private static Class<?> define(SubClassDefiner definer, Class<?> parent) {
    return definer.define(parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX,
        subClassByteCode(definer, parent));
  }

  private static byte[] subClassByteCode(SubClassDefiner definer, Class<?> parent) {
    String name = parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX;
    return SubClassCreator.bytesOf(name.replace('.', '/'), SubClassPlan.of(parent, definer));
  }

  private static Object invoke(Object instance, String methodName) throws Exception {
    Method method = instance.getClass().getMethod(methodName);
    method.setAccessible(true);
    return method.invoke(instance);
  }
}
