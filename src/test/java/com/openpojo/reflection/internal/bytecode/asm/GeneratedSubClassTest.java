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

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.bytecode.ByteCodeFactory;
import com.openpojo.reflection.internal.bytecode.asm.sample.AbstractClassWithVariousAbstractMethods;
import com.openpojo.reflection.internal.bytecode.asm.sample.AnAbstractClassDumper;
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
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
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
  public void extendsAClassCompiledBeforeJava5() throws Exception {
    String className = AnAbstractClassDumper.class.getPackage().getName() + ".AnAbstractJava4Class";
    Class<?> java4Class = new BytesClassLoader(className, AnAbstractClassDumper.dump(className, Opcodes.V1_4))
        .loadClass(className);

    Object instance = RandomFactory.getRandomValue(java4Class);

    Method value = java4Class.getMethod("value");
    assertThat(value.invoke(instance), sameInstance(value.invoke(instance)));
  }

  @Test
  public void extendsAClassThatHasNoClassFile() throws Exception {
    String className = AnAbstractClassDumper.class.getPackage().getName() + ".AnAbstractClassDefinedAtRunTime";
    Class<?> definedAtRunTime = new BytesClassLoader(className, AnAbstractClassDumper.dump(className, Opcodes.V1_5))
        .loadClass(className);
    assertThat(definedAtRunTime.getResourceAsStream("/" + className.replace('.', '/') + ".class"), nullValue());

    assertThat(RandomFactory.getRandomValue(definedAtRunTime), instanceOf(definedAtRunTime));
  }

  @Test
  public void aCopiedConstructorDeclaresTheExceptionsOfTheOneItCopies() throws Exception {
    Class<?> subClass = ByteCodeFactory.getSubClass(AnAbstractWithAThrowingConstructor.class);

    assertThat(subClass.getConstructor(String.class).getExceptionTypes(),
        is(new Class<?>[] { IOException.class, TimeoutException.class }));
  }

  public abstract static class AnAbstractWithAThrowingConstructor {
    public AnAbstractWithAThrowingConstructor(String name) throws IOException, TimeoutException {
    }
  }

  @Test
  public void aCopiedConstructorKeepsItsGenericParameterTypes() throws Exception {
    Class<?> subClass = ByteCodeFactory.getSubClass(AnAbstractWithGenericParameters.class);

    Type[] genericTypes = subClass.getConstructor(Object.class, List.class, Map.class).getGenericParameterTypes();

    assertThat(genericTypes[0], is((Type) Object.class));
    assertThat(genericTypes[1].toString(), is("java.util.List<java.lang.Object>"));
    assertThat(genericTypes[2].toString(), is("java.util.Map<java.lang.String, java.util.List<java.lang.Integer>>"));
  }

  @Test
  public void thePlanHoldsTheSignatureOfEachConstructorItCopies() throws Exception {
    Class<?> parent = AnAbstractWithGenericParameters.class;
    SubClassPlan plan = SubClassPlan.of(parent,
        SubClassDefiner.forParent(parent, parent.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX));

    assertThat(plan.getSignatureOf(parent.getConstructor(Object.class, List.class, Map.class)),
        is("(Ljava/lang/Object;Ljava/util/List<Ljava/lang/Object;>;"
            + "Ljava/util/Map<Ljava/lang/String;Ljava/util/List<Ljava/lang/Integer;>;>;)V"));
  }

  @Test
  public void anInstanceOfTheSubclassItselfGetsArgumentsOfTheGenericTypes() {
    Class<?> subClass = ByteCodeFactory.getSubClass(AnAbstractWithGenericParameters.class);

    AnAbstractWithGenericParameters<?> instance = (AnAbstractWithGenericParameters<?>)
        InstanceFactory.getMostCompleteInstance(PojoClassFactory.getPojoClass(subClass));

    assertThat(instance.many.isEmpty(), is(false));
    assertThat(instance.counts.isEmpty(), is(false));
    Map.Entry<String, List<Integer>> entry = instance.counts.entrySet().iterator().next();
    assertThat(entry.getKey(), instanceOf(String.class));
    assertThat(entry.getValue().isEmpty(), is(false));
    assertThat(entry.getValue().get(0), instanceOf(Integer.class));
  }

  @Test
  public void anInstanceOfTheSubclassOfAnInnerClassGetsArgumentsOfTheGenericTypes() {
    Class<?> subClass = ByteCodeFactory.getSubClass(AnAbstractInnerWithGenericParameters.class);

    AnAbstractInnerWithGenericParameters instance = (AnAbstractInnerWithGenericParameters)
        InstanceFactory.getMostCompleteInstance(PojoClassFactory.getPojoClass(subClass));

    assertThat(instance.names.isEmpty(), is(false));
    assertThat((Object) instance.names.get(0), instanceOf(String.class));
  }

  public abstract class AnAbstractInnerWithGenericParameters {
    final List<String> names;

    public AnAbstractInnerWithGenericParameters(List<String> names) {
      this.names = names;
    }
  }

  public abstract static class AnAbstractWithGenericParameters<T> {
    final List<T> many;
    final Map<String, List<Integer>> counts;

    public AnAbstractWithGenericParameters(T one, List<T> many, Map<String, List<Integer>> counts) {
      this.many = many;
      this.counts = counts;
    }
  }

  @Test
  public void refusesAClassWhoseConstructorNamesAGenericTypeThatIsMissing() throws Exception {
    assertRefusedForTheMissingType("AnAbstractWithAMissingTypeArgument", "Lcom/example/Missing;");
  }

  @Test
  public void refusesAClassWhoseConstructorNamesAMissingTypeAsTheBoundOfAWildcard() throws Exception {
    assertRefusedForTheMissingType("AnAbstractWithAMissingWildcardBound", "+Lcom/example/Missing;");
  }

  private static void assertRefusedForTheMissingType(String simpleName, String typeArgument) throws Exception {
    String className = AnAbstractClassDumper.class.getPackage().getName() + "." + simpleName;
    Class<?> sample = new BytesClassLoader(className, anAbstractClassTakingAListOf(typeArgument, className))
        .loadClass(className);

    try {
      ByteCodeFactory.getSubClass(sample);
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), is("Cannot generate a subclass of [" + className + "]: constructor [public "
          + className + "(java.util.List)] names [com.example.Missing], which is not on the test classpath. Put it"
          + " there, or leave it out of validation with FilterNonConcrete if it is the class under test, or register a"
          + " RandomGenerator for it with RandomFactory.addRandomGenerator if it is the type of a field or argument."));
      return;
    }
    fail("A subclass was generated although the generic types of a constructor cannot be read");
  }

  /**
   * An abstract class with a no-argument constructor and one that takes a List of the type argument, which names a
   * class no loader has.
   */
  private static byte[] anAbstractClassTakingAListOf(String typeArgument, String className) {
    ClassWriter cw = new ClassWriter(0);
    cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC + Opcodes.ACC_SUPER + Opcodes.ACC_ABSTRACT,
        className.replace('.', '/'), null, "java/lang/Object", null);
    callsObjectsConstructor(cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null), 1);
    callsObjectsConstructor(cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "(Ljava/util/List;)V",
        "(Ljava/util/List<" + typeArgument + ">;)V", null), 2);
    cw.visitEnd();
    return cw.toByteArray();
  }

  private static void callsObjectsConstructor(MethodVisitor mv, int locals) {
    mv.visitCode();
    mv.visitVarInsn(Opcodes.ALOAD, 0);
    mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
    mv.visitInsn(Opcodes.RETURN);
    mv.visitMaxs(1, locals);
    mv.visitEnd();
  }

  @Test
  public void aSyntheticConstructorIsNotCopied() {
    assertThat("The compiler added no synthetic constructor to the sample", hasASyntheticConstructor(
        AnAbstractWithASyntheticConstructor.class), is(true));

    Constructor<?>[] copied = ByteCodeFactory.getSubClass(AnAbstractWithASyntheticConstructor.class)
        .getDeclaredConstructors();

    assertThat(copied.length, is(1));
    assertThat(copied[0].getParameterTypes(), is(new Class<?>[] { int.class }));
  }

  private static boolean hasASyntheticConstructor(Class<?> type) {
    for (Constructor<?> constructor : type.getDeclaredConstructors())
      if (constructor.isSynthetic())
        return true;
    return false;
  }

  /**
   * Compiled for Java 8, the anonymous subclass reaches the private constructor through a synthetic one the
   * compiler adds.
   */
  public abstract static class AnAbstractWithASyntheticConstructor {
    private AnAbstractWithASyntheticConstructor(String name) {
    }

    public AnAbstractWithASyntheticConstructor(int count) {
    }

    static AnAbstractWithASyntheticConstructor throughThePrivateConstructor() {
      return new AnAbstractWithASyntheticConstructor("a name") {
      };
    }
  }

  @Test
  public void itsConstructorsAreListedInTheOrderOfTheClassItExtends() {
    Class<?> subClass = ByteCodeFactory.getSubClass(AnAbstractWithConstructorsOfOneLength.class);

    List<Class<?>> taken = new ArrayList<Class<?>>();
    for (PojoMethod constructor : PojoClassFactory.getPojoClass(subClass).getPojoConstructors())
      taken.add(constructor.getParameterTypes()[0]);

    assertThat(taken, is(Arrays.<Class<?>>asList(Integer.class, String.class, BigDecimal.class,
        AnAbstractWithConstructorsOfOneLength.class)));
  }

  @Test
  public void aRandomInstanceIsMadeThroughTheFirstListedConstructor() {
    AnAbstractWithConstructorsOfOneLength instance =
        RandomFactory.getRandomValue(AnAbstractWithConstructorsOfOneLength.class);

    assertThat(instance.madeThrough, is("Integer"));
  }

  public abstract static class AnAbstractWithConstructorsOfOneLength {
    final String madeThrough;

    public AnAbstractWithConstructorsOfOneLength(AnAbstractWithConstructorsOfOneLength other) {
      madeThrough = "its own class";
    }

    public AnAbstractWithConstructorsOfOneLength(String text) {
      madeThrough = "String";
    }

    public AnAbstractWithConstructorsOfOneLength(BigDecimal number) {
      madeThrough = "BigDecimal";
    }

    public AnAbstractWithConstructorsOfOneLength(Integer number) {
      madeThrough = "Integer";
    }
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
   * Defines one class from its bytes, as code that makes classes at run time does: the class has no class file.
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
