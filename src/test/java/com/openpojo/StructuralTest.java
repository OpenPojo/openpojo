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

package com.openpojo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.java.load.ClassUtil;
import com.openpojo.structural.sampleclasses.internal.InternalException;
import com.openpojo.structural.sampleclasses.internal.InternalInterface;
import com.openpojo.structural.sampleclasses.internal.InternalType;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.rule.impl.TestClassMustBeProperlyNamedRule;
import com.openpojo.validation.test.Tester;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClassesRecursively;

/**
 * @author oshoukry
 */
public class StructuralTest {
  private static final Class<?>[] NON_INSTANTIABLES = new Class<?>[] {
      com.openpojo.random.RandomFactory.class
      ,com.openpojo.random.RandomSource.class
      ,com.openpojo.log.LoggerFactory.class
      ,com.openpojo.business.BusinessIdentity.class
      ,com.openpojo.reflection.internal.impl.PojoMethodFactory.class
      ,com.openpojo.reflection.internal.impl.PojoParameterFactory.class
      ,com.openpojo.reflection.internal.impl.ParameterizableFactory.class
      ,com.openpojo.reflection.internal.impl.PojoFieldFactory.class
      ,com.openpojo.reflection.impl.PojoClassFactory.class
      ,com.openpojo.reflection.internal.impl.PojoPackageFactory.class
      ,com.openpojo.reflection.internal.cache.PojoCache.class
      ,com.openpojo.reflection.internal.construct.ConstructorBinder.class
      ,com.openpojo.reflection.construct.InstanceFactory.class
      ,com.openpojo.reflection.internal.construct.PermittedSubclasses.class
      ,com.openpojo.reflection.internal.construct.ConstructorArguments.class
      ,com.openpojo.reflection.internal.utils.ObjectToString.class
      ,com.openpojo.reflection.utils.AttributeHelper.class
      ,com.openpojo.reflection.internal.utils.AttributeHelper.class
      ,com.openpojo.reflection.internal.utils.ToStringHelper.class
      ,com.openpojo.reflection.internal.facade.FacadeFactory.class
      ,com.openpojo.random.internal.util.Helper.class
      ,com.openpojo.random.internal.NamedTypes.class
      ,com.openpojo.random.internal.thread.GeneratedRandomValues.class
      ,com.openpojo.log.utils.MessageFormatter.class
      ,com.openpojo.log.internal.MessageFormatter.class
      ,com.openpojo.business.identity.IdentityFactory.class
      ,com.openpojo.business.internal.utils.BusinessIdentityUtils.class
      ,com.openpojo.business.internal.utils.BusinessPojoHelper.class
      ,com.openpojo.business.internal.utils.OnePassIdentity.class
      ,com.openpojo.validation.internal.utils.CloseableHelper.class
      ,com.openpojo.validation.internal.utils.ToStringHelper.class
      ,com.openpojo.validation.utils.ValidationHelper.class
      ,com.openpojo.reflection.coverage.service.PojoCoverageFilterServiceFactory.class
      ,com.openpojo.reflection.internal.type.Resolver.class
      ,com.openpojo.reflection.internal.bytecode.ByteCodeFactory.class
      ,com.openpojo.reflection.java.load.ClassUtil.class
      ,com.openpojo.reflection.internal.runtime.ClassUtil.class
      ,com.openpojo.reflection.internal.version.VersionParser.class
      ,com.openpojo.reflection.internal.version.VersionFactory.class
      ,com.openpojo.random.internal.util.MapHelper.class
      ,com.openpojo.random.internal.util.CollectionHelper.class
      ,com.openpojo.reflection.internal.bytecode.asm.ClassReaderFactory.class
      ,com.openpojo.reflection.internal.bytecode.asm.FieldAccessReader.class
      ,com.openpojo.reflection.internal.bytecode.asm.ASMRequirement.class
      ,com.openpojo.reflection.internal.packageloader.Helper.class
      ,com.openpojo.random.internal.util.ReflectionHelper.class
      ,com.openpojo.validation.affirm.Affirm.class
      ,com.openpojo.validation.internal.Affirm.class
      ,com.openpojo.reflection.internal.runtime.Accessibility.class
      ,com.openpojo.reflection.internal.runtime.ContextClassLoader.class
      ,com.openpojo.reflection.internal.runtime.JavaRuntime.class
      ,com.openpojo.reflection.internal.runtime.JavaTypes.class
      ,com.openpojo.reflection.internal.service.StrictPackageScan.class
      ,ClassUtil.loadClass("com.openpojo.reflection.internal.bytecode.asm.AbstractMethods")
      ,ClassUtil.loadClass("com.openpojo.reflection.internal.bytecode.asm.ConstructorSignature")
      ,ClassUtil.loadClass("com.openpojo.reflection.internal.bytecode.asm.ReturnTypes")
      ,ClassUtil.loadClass("com.openpojo.reflection.internal.impl.FieldUses")
      ,ClassUtil.loadClass("com.openpojo.reflection.internal.impl.JdkDeclaredMethods")
      ,ClassUtil.loadClass("com.openpojo.reflection.internal.bytecode.asm.RuntimePackage")
      ,ClassUtil.loadClass("com.openpojo.validation.test.impl.SeededMessage")
      ,ClassUtil.loadClass("com.openpojo.validation.test.impl.DifferentValues")
      ,ClassUtil.loadClass("com.openpojo.reflection.InheritedFields")
      ,com.openpojo.reflection.internal.impl.AccessorSearch.class
  };

  private Validator validator;

  @Before
  public void setup() {
    validator = ValidatorBuilder.create()
        .with(new TestClassMustBeProperlyNamedRule())
        .build();
  }

  @Test
  public void allTestsMustEndWithTest() {
    List<PojoClass> pojoClasses = getPojoClassesRecursively("com.openpojo");
    validator.validate(pojoClasses);
  }

  @Test
  public void shouldNotBeConstructed() {
    Validator validator = ValidatorBuilder.create()
        .with(new NonInstantiableTester())
        .build();

    for (Class<?> nonInstantiable : NON_INSTANTIABLES)
      validator.validate(getPojoClass(nonInstantiable));
  }

  private static class NonInstantiableTester implements Tester {
    public void run(PojoClass pojoClass) {
      Affirm.affirmEquals("Should have only one constructor [" + pojoClass.getName() + "]",
          1,
          pojoClass.getPojoConstructors().size());
      PojoMethod constructor = pojoClass.getPojoConstructors().get(0);
      Affirm.affirmTrue("Constructor should be private [" + pojoClass.getName() + "]", constructor.isPrivate());
      try {
        InstanceFactory.getInstance(pojoClass);
        Affirm.fail("Class [" + pojoClass.getName() + "] should have throw exception upon creation");
      } catch (ReflectionException re) {
        Throwable actual = re;
        while (actual != null && !(actual instanceof UnsupportedOperationException))
          actual = actual.getCause();

        if (actual == null)
          Affirm.fail("Expected " + UnsupportedOperationException.class.getName()
              + " to be thrown when constructing [" + pojoClass.getName() + "] but was " + re);
        else
          Affirm.affirmEquals("Expected message miss-match"
              , pojoClass.getName() + " should not be constructed!"
              , actual.getMessage());
      }
    }
  }

  @Test
  public void verifyNonInstantiableList() {
    List<Class<?>> nonInstantiables = Arrays.asList(NON_INSTANTIABLES);
    List<PojoClass> staticClasses = getPojoClassesRecursively("com.openpojo", new NonStaticClassesFilter());
    for (PojoClass entry : staticClasses)
      Affirm.affirmContains("Detected class [" + entry.getName() + "] not being tested", entry.getClazz(), nonInstantiables);

    for (Class<?> nonInstantiable : nonInstantiables)
      Affirm.affirmContains("Detected class [" + nonInstantiable.getName() + "] being tested but was filtered out",
          getPojoClass(nonInstantiable), staticClasses);
  }

  /**
   * Packages named internal are not API and the api-check leaves them out (#222), so no API may name one of their
   * types: not as a superclass or interface, nor in a public or protected field, method or constructor, nor as the
   * bound of a type parameter any of these declares.
   */
  @Test
  public void noApiNamesAnInternalType() {
    List<Class<?>> classes = new ArrayList<Class<?>>();
    for (PojoClass pojoClass : getPojoClassesRecursively("com.openpojo", new MainClassesFilter()))
      classes.add(pojoClass.getClazz());
    Assert.assertTrue("The scan should reach OpenPojo's API, such as ValidatorBuilder",
        classes.contains(ValidatorBuilder.class));

    Assert.assertEquals("API that names an internal type", Collections.<String>emptyList(), leaksIn(classes));
  }

  @Test
  public void eachWayAnApiCanNameAnInternalTypeIsFound() {
    Map<Class<?>, String> leakByClass = new LinkedHashMap<Class<?>, String>();
    leakByClass.put(ExtendsAnInternalType.class, "ExtendsAnInternalType extends");
    leakByClass.put(ImplementsAnInternalType.class, "ImplementsAnInternalType implements");
    leakByClass.put(AnInternalField.class, "AnInternalField.internal");
    leakByClass.put(AnInternalConstructorParameter.class, "AnInternalConstructorParameter(");
    leakByClass.put(AnInternalReturnType.class, "AnInternalReturnType.internal()");
    leakByClass.put(AnInternalTypeArgument.class, "AnInternalTypeArgument.internals()");
    leakByClass.put(AnInternalWildcardBound.class, "AnInternalWildcardBound.use(");
    leakByClass.put(AnInternalGenericArray.class, "AnInternalGenericArray.internals()");
    leakByClass.put(AnInternalExceptionType.class, "AnInternalExceptionType.fail() throws");
    leakByClass.put(AnInternalClassTypeBound.class, "AnInternalClassTypeBound <T>");
    leakByClass.put(AnInternalMethodTypeBound.class, "AnInternalMethodTypeBound.use(T,U) <U>");
    leakByClass.put(InheritsAnInternalMethod.class, "HiddenBaseWithAnInternalMethod.internal()");
    leakByClass.put(InheritsAnInternalField.class, "HiddenBaseWithAnInternalField.internal");
    leakByClass.put(InheritsAnInternalInterface.class, "HiddenBaseWithAnInternalInterface implements");
    for (Map.Entry<Class<?>, String> entry : leakByClass.entrySet()) {
      List<String> leaks = leaksIn(Collections.<Class<?>>singletonList(entry.getKey()));
      Assert.assertEquals("One leak in " + entry.getKey().getSimpleName() + ": " + leaks, 1, leaks.size());
      Assert.assertTrue("Expected [" + entry.getValue() + "] in " + leaks, leaks.get(0).contains(entry.getValue()));
    }
  }

  @Test
  public void anInternalTypeOutOfTheApiIsNotALeak() {
    Assert.assertEquals(Collections.<String>emptyList(),
        leaksIn(Arrays.<Class<?>>asList(UsesInternalTypesPrivately.class, HiddenClass.class)));
  }

  private static List<String> leaksIn(Iterable<Class<?>> classes) {
    List<String> leaks = new ArrayList<String>();
    for (Class<?> clazz : classes) {
      if (isInternal(clazz) || !isVisible(clazz))
        continue;
      addBoundLeaks(leaks, clazz.getName(), clazz.getTypeParameters());
      for (Constructor<?> constructor : clazz.getDeclaredConstructors())
        if (isVisible(constructor.getModifiers()) && !constructor.isSynthetic()) {
          addBoundLeaks(leaks, constructor.toGenericString(), constructor.getTypeParameters());
          addLeaks(leaks, constructor.toGenericString(), constructor.getGenericParameterTypes());
        }
      addInheritableLeaks(leaks, clazz);
      for (Class<?> hidden = clazz.getSuperclass(); hidden != null && !isVisible(hidden);
           hidden = hidden.getSuperclass())
        addInheritableLeaks(leaks, hidden);
    }
    return leaks;
  }

  /**
   * What a class passes on to a subclass: its supertypes and its public and protected fields and methods. A visible
   * class is also checked for these of its superclasses that are not visible, as its API includes what they declare.
   */
  private static void addInheritableLeaks(List<String> leaks, Class<?> clazz) {
    addLeaks(leaks, clazz.getName() + " extends", clazz.getGenericSuperclass());
    for (Type implemented : clazz.getGenericInterfaces())
      addLeaks(leaks, clazz.getName() + " implements", implemented);
    for (Field field : clazz.getDeclaredFields())
      if (isVisible(field.getModifiers()) && !field.isSynthetic())
        addLeaks(leaks, field.toGenericString(), field.getGenericType());
    for (Method method : clazz.getDeclaredMethods())
      if (isVisible(method.getModifiers()) && !method.isSynthetic()) {
        addBoundLeaks(leaks, method.toGenericString(), method.getTypeParameters());
        addLeaks(leaks, method.toGenericString(), method.getGenericReturnType());
        addLeaks(leaks, method.toGenericString(), method.getGenericParameterTypes());
        addLeaks(leaks, method.toGenericString(), method.getGenericExceptionTypes());
      }
  }

  private static boolean isVisible(Class<?> clazz) {
    for (Class<?> enclosing = clazz; enclosing != null; enclosing = enclosing.getEnclosingClass())
      if (!isVisible(enclosing.getModifiers()))
        return false;
    return true;
  }

  private static boolean isVisible(int modifiers) {
    return Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers);
  }

  private static boolean isInternal(Class<?> clazz) {
    String name = clazz.getName();
    String packageName = name.lastIndexOf('.') < 0 ? "" : name.substring(0, name.lastIndexOf('.'));
    return packageName.endsWith(".internal") || packageName.contains(".internal.");
  }

  /**
   * A type variable is checked where it is declared, by its bounds, and passed over where it is used, so a bound such
   * as {@code T extends Comparable<T>} does not loop.
   */
  private static void addBoundLeaks(List<String> leaks, String member, TypeVariable<?>... typeParameters) {
    for (TypeVariable<?> typeParameter : typeParameters)
      addLeaks(leaks, member + " <" + typeParameter.getName() + ">", typeParameter.getBounds());
  }

  private static void addLeaks(List<String> leaks, String member, Type... types) {
    for (Type type : types)
      if (type instanceof Class) {
        Class<?> clazz = (Class<?>) type;
        while (clazz.isArray())
          clazz = clazz.getComponentType();
        if (isInternal(clazz))
          leaks.add(member + " names " + clazz.getName());
      } else if (type instanceof ParameterizedType) {
        addLeaks(leaks, member, ((ParameterizedType) type).getRawType());
        addLeaks(leaks, member, ((ParameterizedType) type).getActualTypeArguments());
      } else if (type instanceof WildcardType) {
        addLeaks(leaks, member, ((WildcardType) type).getUpperBounds());
        addLeaks(leaks, member, ((WildcardType) type).getLowerBounds());
      } else if (type instanceof GenericArrayType) {
        addLeaks(leaks, member, ((GenericArrayType) type).getGenericComponentType());
      }
  }

  /**
   * OpenPojo's own classes, told apart from the tests by their output folder. This test's sample classes, which leak on
   * purpose, are also left out by name, in case a build puts the tests elsewhere.
   */
  private static class MainClassesFilter implements PojoClassFilter {
    public boolean include(PojoClass pojoClass) {
      return !pojoClass.getSourcePath().contains("test-classes") && !pojoClass.isSynthetic()
          && !pojoClass.getName().startsWith(StructuralTest.class.getName() + "$")
          && !pojoClass.getName().startsWith(InternalType.class.getPackage().getName() + ".");
    }
  }

  private static class NonStaticClassesFilter implements PojoClassFilter {
    private Set<String> excluded = new HashSet<String>();

    private NonStaticClassesFilter() {
      excluded.add(com.openpojo.random.internal.util.SomeRoleUnresolved.class.getName());
      excluded.add(com.openpojo.random.internal.util.SomeRole.class.getName());
    }

    public boolean include(PojoClass pojoClass) {

      if (pojoClass.getSourcePath().contains("test-classes")
          || RuntimeException.class.isAssignableFrom(pojoClass.getClazz())
          || excluded.contains(pojoClass.getName())
          || pojoClass.isSynthetic()
          || pojoClass.isInterface()
          || pojoClass.isEnum()
          || (pojoClass.isNestedClass() && pojoClass.isPrivate()))
        return false;

      boolean includeReturn = true;
      for (PojoMethod method : pojoClass.getPojoMethods())
      if (!method.isSynthetic() && !method.isConstructor())
        includeReturn &= method.isStatic();

      return includeReturn;
    }
  }

  public static class ExtendsAnInternalType extends InternalType {
  }

  public static class ImplementsAnInternalType implements InternalInterface {
  }

  public static class AnInternalField {
    public InternalType internal;
  }

  public static class AnInternalConstructorParameter {
    protected AnInternalConstructorParameter(InternalType internal) {
    }
  }

  public static class AnInternalReturnType {
    public InternalType internal() {
      return null;
    }
  }

  public static class AnInternalTypeArgument {
    public List<InternalType> internals() {
      return null;
    }
  }

  public static class AnInternalWildcardBound {
    public void use(List<? super InternalType> internals) {
    }
  }

  public static class AnInternalGenericArray {
    public List<InternalType>[] internals() {
      return null;
    }
  }

  public static class AnInternalExceptionType {
    public void fail() throws InternalException {
    }
  }

  public static class AnInternalClassTypeBound<T extends InternalType> {
  }

  public static class AnInternalMethodTypeBound {
    public <T extends Comparable<T>, U extends InternalType> void use(T comparable, U internal) {
    }
  }

  public static class InheritsAnInternalMethod extends HiddenBaseWithAnInternalMethod {
  }

  public static class InheritsAnInternalField extends HiddenBaseWithAnInternalField {
  }

  public static class InheritsAnInternalInterface extends HiddenBaseWithAnInternalInterface {
  }

  static class HiddenBaseWithAnInternalMethod {
    public InternalType internal() {
      return null;
    }
  }

  static class HiddenBaseWithAnInternalField {
    protected InternalType internal;
  }

  static class HiddenBaseWithAnInternalInterface implements InternalInterface {
  }

  public static class UsesInternalTypesPrivately {
    private InternalType internal;

    InternalType internal() {
      return internal;
    }
  }

  private static class HiddenClass {
    public InternalType internal;
  }
}
