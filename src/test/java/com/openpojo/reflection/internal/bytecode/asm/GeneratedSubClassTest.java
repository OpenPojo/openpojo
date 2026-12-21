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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.bytecode.ByteCodeFactory;
import com.openpojo.reflection.internal.bytecode.asm.sample.AbstractClassWithVariousAbstractMethods;
import com.openpojo.reflection.internal.bytecode.asm.sample.AnAbstractJava5ClassDumper;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AGreeter;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.ANamed;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractExtendingAHiddenMethod;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractGrandchild;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractGreeter;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractInheritingAMethodReturningAHiddenType;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractIntegerSupplier;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractNamed;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractReturningANonPublicType;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractShadowingAHiddenMethod;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractStringSupplier;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractWithAPackagePrivateConstructor;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractWithAPackagePrivateMethod;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractWithOnlyAPrivateConstructor;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.other.AChildOfBothDeclarations;
import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.other.AnAbstractWithAHiddenMethod;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.fail;

public class GeneratedSubClassTest {
  private static final String NON_PUBLIC_ABSTRACT_NAMED = AnAbstractNamed.class.getPackage().getName()
      + ".ANonPublicAbstractNamed";

  @Test
  public void implementsAnAbstractMethodInheritedFromAnInterface() {
    assertThat(RandomFactory.getRandomValue(AnAbstractNamed.class).getName(), notNullValue());
  }

  @Test
  public void implementsAnAbstractMethodInheritedFromAnAbstractGrandparent() {
    assertThat(RandomFactory.getRandomValue(AnAbstractGrandchild.class).fromGrandparent(), notNullValue());
  }

  @Test
  public void implementsAPackagePrivateAbstractMethod() {
    assertThat(RandomFactory.getRandomValue(AnAbstractWithAPackagePrivateMethod.class).callPackagePrivate(),
        notNullValue());
  }

  @Test
  public void extendsANonPublicAbstractClass() throws Exception {
    Object instance = RandomFactory.getRandomValue(Class.forName(NON_PUBLIC_ABSTRACT_NAMED));

    assertThat(((ANamed) instance).getName(), notNullValue());
    assertThat(invoke(instance, "callPackagePrivate"), notNullValue());
  }

  @Test
  public void returnsTheTypeAGenericInterfaceIsBoundTo() {
    String value = RandomFactory.getRandomValue(AnAbstractStringSupplier.class).get();
    assertThat(value, notNullValue());
  }

  @Test
  public void returnsTheTypeAGenericSuperclassIsBoundTo() {
    Integer value = RandomFactory.getRandomValue(AnAbstractIntegerSupplier.class).get();
    assertThat(value, notNullValue());
  }

  @Test
  public void implementsOnceAMethodDeclaredTwiceAcrossPackages() {
    assertThat(RandomFactory.getRandomValue(AChildOfBothDeclarations.class).declaredTwice(), notNullValue());
  }

  @Test
  public void keepsAnInheritedDefaultMethod() {
    AnAbstractGreeter greeter = RandomFactory.getRandomValue(AnAbstractGreeter.class);

    assertThat(greeter.greet(), is(AGreeter.GREETING));
    assertThat(greeter.name(), notNullValue());
  }

  @Test
  public void refusesAPackagePrivateAbstractMethodDeclaredInAnotherPackage() {
    String message = refusalFor(AnAbstractExtendingAHiddenMethod.class);

    assertThat(message, containsString(AnAbstractExtendingAHiddenMethod.class.getName()));
    assertThat(message, containsString("hidden()"));
    assertThat(message, containsString(AnAbstractWithAHiddenMethod.class.getPackage().getName()));
  }

  @Test
  public void refusesAPackagePrivateAbstractMethodThatAMethodInAnotherPackageShadows() {
    String message = refusalFor(AnAbstractShadowingAHiddenMethod.class);

    assertThat(message, containsString(AnAbstractWithAHiddenMethod.class.getName() + ".hidden()"));
  }

  @Test
  public void refusesAnInheritedMethodReturningATypeNotPublicOutsideItsPackage() {
    String message = refusalFor(AnAbstractInheritingAMethodReturningAHiddenType.class);

    assertThat(message, containsString(AnAbstractWithAHiddenMethod.class.getPackage().getName()
        + ".AHiddenType], which is not public"));
  }

  @Test
  public void refusesAPackagePrivateAbstractMethodFromALoaderThatCannotSeeOpenPojo() throws Exception {
    String message = refusalFor(new IsolatedClassLoader().loadClass(AnAbstractWithAPackagePrivateMethod.class.getName()));

    assertThat(message, containsString("packagePrivate()] is package-private"));
  }

  @Test
  public void anImplementedMethodHasNoGenericSignatureNamingItsParentsTypeVariables() throws Exception {
    Class<?> subClass = ByteCodeFactory.getSubClass(AGenericAbstract.class);

    assertThat(subClass.getMethod("get").getGenericReturnType(), sameInstance((Object) Object.class));
  }

  public abstract static class AGenericAbstract<T> {
    public abstract T get();
  }

  @Test
  public void passesMultiDimensionalArraysToTheParentsConstructor() throws Exception {
    Class<? extends AnAbstractWithMultiDimensionalArrays> subClass =
        ByteCodeFactory.getSubClass(AnAbstractWithMultiDimensionalArrays.class);
    int[][] ints = { { 1 }, { 2, 3 } };
    String[][] strings = { { "one" } };
    boolean[][][] flags = { { { true } } };
    long[][] longs = { { 4L } };

    AnAbstractWithMultiDimensionalArrays instance = subClass.getConstructor(long.class, int[][].class, double.class,
        String[][].class, boolean[][][].class, long[][].class, int.class).newInstance(5L, ints, 6.0, strings, flags,
        longs, 7);

    assertThat(instance.first, is(5L));
    assertThat(instance.ints, sameInstance(ints));
    assertThat(instance.middle, is(6.0));
    assertThat(instance.strings, sameInstance(strings));
    assertThat(instance.flags, sameInstance(flags));
    assertThat(instance.longs, sameInstance(longs));
    assertThat(instance.last, is(7));
  }

  @Test
  public void makesARandomInstanceOfAClassTakingMultiDimensionalArrays() {
    assertThat(RandomFactory.getRandomValue(AnAbstractWithMultiDimensionalArrays.class), notNullValue());
  }

  public abstract static class AnAbstractWithMultiDimensionalArrays {
    final long first;
    final int[][] ints;
    final double middle;
    final String[][] strings;
    final boolean[][][] flags;
    final long[][] longs;
    final int last;

    protected AnAbstractWithMultiDimensionalArrays(long first, int[][] ints, double middle, String[][] strings,
                                                   boolean[][][] flags, long[][] longs, int last) {
      this.first = first;
      this.ints = ints;
      this.middle = middle;
      this.strings = strings;
      this.flags = flags;
      this.longs = longs;
      this.last = last;
    }
  }

  @Test
  public void refusesAClassWithNoConstructorASubclassCanCall() {
    String message = refusalFor(AnAbstractWithOnlyAPrivateConstructor.class);

    assertThat(message, containsString(AnAbstractWithOnlyAPrivateConstructor.class.getName()));
    assertThat(message, containsString("constructor"));
  }

  @Test
  public void extendsANonPublicClassFromAnotherLoaderThatSeesOpenPojo() throws Exception {
    ChildFirstClassLoader loader = new ChildFirstClassLoader(AnAbstractNamed.class);
    Class<?> nonPublic = loader.loadClass(NON_PUBLIC_ABSTRACT_NAMED);
    assertThat(nonPublic.getClassLoader(), sameInstance((ClassLoader) loader));

    Object instance = RandomFactory.getRandomValue(nonPublic);

    assertThat(invoke(instance, "getName"), notNullValue());
    assertThat(invoke(instance, "callPackagePrivate"), notNullValue());
  }

  @Test
  public void extendsAPublicClassFromALoaderThatCannotSeeOpenPojo() throws Exception {
    Class<?> named = new IsolatedClassLoader().loadClass(AnAbstractNamed.class.getName());

    Object instance = RandomFactory.getRandomValue(named);

    assertThat(invoke(instance, "getName"), notNullValue());
  }

  @Test
  public void refusesANonPublicClassFromALoaderThatCannotSeeOpenPojo() throws Exception {
    String message = refusalFor(new IsolatedClassLoader().loadClass(NON_PUBLIC_ABSTRACT_NAMED));

    assertThat(message, containsString(NON_PUBLIC_ABSTRACT_NAMED));
    assertThat(message, containsString("OpenPojo"));
    assertThat(message, containsString("not public"));
  }

  @Test
  public void callsAPackagePrivateConstructor() {
    assertThat(RandomFactory.getRandomValue(AnAbstractWithAPackagePrivateConstructor.class).getName(), notNullValue());
  }

  @Test
  public void refusesAClassWhoseConstructorsArePackagePrivateFromALoaderThatCannotSeeOpenPojo() throws Exception {
    String message = refusalFor(new IsolatedClassLoader().loadClass(AnAbstractWithAPackagePrivateConstructor.class.getName()));

    assertThat(message, containsString("constructors are package-private"));
  }

  @Test
  public void refusesAMethodReturningANonPublicTypeFromALoaderThatCannotSeeOpenPojo() throws Exception {
    String message = refusalFor(new IsolatedClassLoader().loadClass(AnAbstractReturningANonPublicType.class.getName()));

    assertThat(message, containsString(NON_PUBLIC_ABSTRACT_NAMED + "], which is not public"));
  }

  @Test
  public void extendsAProtectedNestedClassFromALoaderThatCannotSeeOpenPojo() throws Exception {
    Class<?> nested = new IsolatedClassLoader().loadClass(AnAbstractNamed.class.getPackage().getName()
        + ".AnOuter$AProtectedNested");

    assertThat(invoke(RandomFactory.getRandomValue(nested), "getName"), notNullValue());
  }

  @Test
  public void aRefusalSaysHowToSkipTheClass() {
    String message = refusalFor(AnAbstractWithOnlyAPrivateConstructor.class);

    assertThat(message, containsString("FilterNonConcrete"));
    assertThat(message, containsString("RandomFactory.addRandomGenerator"));
  }

  @Test
  public void generatesASubclassOfEachClassEvenWhenTwoLoadersShareItsName() throws Exception {
    Class<?> sameName = new ChildFirstClassLoader(AnAbstractNamed.class).loadClass(AnAbstractNamed.class.getName());

    assertThat(ByteCodeFactory.getSubClass(AnAbstractNamed.class).getSuperclass(),
        sameInstance((Object) AnAbstractNamed.class));
    assertThat(ByteCodeFactory.getSubClass(sameName).getSuperclass(), sameInstance((Object) sameName));
  }

  /**
   * An AbstractList whose size() changed on each call would never finish its hashCode().
   */
  @Test
  public void anImplementedMethodReturnsTheSameValueOnEveryCallToTheSameInstance() throws Exception {
    AbstractClassWithVariousAbstractMethods instance =
        RandomFactory.getRandomValue(AbstractClassWithVariousAbstractMethods.class);

    for (Method method : AbstractClassWithVariousAbstractMethods.class.getDeclaredMethods()) {
      if (!Modifier.isAbstract(method.getModifiers()) || method.getReturnType() == void.class)
        continue;
      Object first = method.invoke(instance, randomArgumentsFor(method));
      for (int call = 0; call < 3; call++) {
        Object again = method.invoke(instance, randomArgumentsFor(method));
        if (method.getReturnType().isPrimitive())
          assertThat(method.toString(), again, is(first));
        else
          assertThat(method.toString(), again, sameInstance(first));
      }
    }
  }

  @Test
  public void keepsTheValueOfAMethodOfAClassCompiledForJava5() throws Exception {
    String className = AnAbstractJava5ClassDumper.class.getPackage().getName() + ".AnAbstractJava5Class";
    Class<?> java5Class = new BytesClassLoader(className, AnAbstractJava5ClassDumper.dump(className))
        .loadClass(className);

    Object instance = RandomFactory.getRandomValue(java5Class);

    Method value = java5Class.getMethod("value");
    Method count = java5Class.getMethod("count");
    assertThat(value.invoke(instance), sameInstance(value.invoke(instance)));
    assertThat(count.invoke(instance), is(count.invoke(instance)));
  }

  @Test
  public void eachInstanceKeepsItsOwnValues() {
    AnAbstractIntegerSupplier first = RandomFactory.getRandomValue(AnAbstractIntegerSupplier.class);
    AnAbstractIntegerSupplier second = RandomFactory.getRandomValue(AnAbstractIntegerSupplier.class);

    for (int attempt = 0; attempt < 20 && first.get().equals(second.get()); attempt++)
      second = RandomFactory.getRandomValue(AnAbstractIntegerSupplier.class);

    assertThat(first.get().equals(second.get()), is(false));
  }

  @Test
  public void theFieldsKeepingTheValuesArePrivateSyntheticAndTransient() throws Exception {
    Class<?> subClass = ByteCodeFactory.getSubClass(AbstractClassWithVariousAbstractMethods.class);

    int instanceFields = 0;
    for (Field field : subClass.getDeclaredFields()) {
      if (Modifier.isStatic(field.getModifiers()))
        continue;
      instanceFields++;
      assertThat(field.toString(), field.isSynthetic(), is(true));
      assertThat(field.toString(), Modifier.isTransient(field.getModifiers()), is(true));
      assertThat(field.toString(), Modifier.isPrivate(field.getModifiers()), is(true));
    }
    assertThat(instanceFields > 0, is(true));
  }

  /**
   * Defines one class from its bytes and serves them as its class file, which the subclass generator reads.
   */
  private static final class BytesClassLoader extends ClassLoader {
    private final String className;
    private final byte[] bytes;

    private BytesClassLoader(String className, byte[] bytes) {
      super(BytesClassLoader.class.getClassLoader());
      this.className = className;
      this.bytes = bytes.clone();
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
      if (!name.equals(className))
        throw new ClassNotFoundException(name);
      return defineClass(name, bytes, 0, bytes.length);
    }

    @Override
    public InputStream getResourceAsStream(String name) {
      if (name.equals(className.replace('.', '/') + ".class"))
        return new ByteArrayInputStream(bytes);
      return super.getResourceAsStream(name);
    }
  }

  private static Object[] randomArgumentsFor(Method method) {
    Object[] arguments = new Object[method.getParameterTypes().length];
    for (int index = 0; index < arguments.length; index++)
      arguments[index] = RandomFactory.getRandomValue(method.getParameterTypes()[index]);
    return arguments;
  }

  private static String refusalFor(Class<?> type) {
    try {
      ByteCodeFactory.getSubClass(type);
    } catch (ReflectionException refusal) {
      return refusal.getMessage();
    }
    fail("Expected a subclass of [" + type.getName() + "] to be refused");
    return null;
  }

  private static Object invoke(Object instance, String methodName) throws Exception {
    Method method = instance.getClass().getMethod(methodName);
    method.setAccessible(true);
    return method.invoke(instance);
  }
}
