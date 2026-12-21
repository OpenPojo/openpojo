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

package com.openpojo.reflection.impl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.filters.FilterNonConcrete;
import com.openpojo.reflection.internal.bytecode.asm.SimpleClassLoader;
import com.openpojo.reflection.internal.impl.sample.classes.AClassWithBadMethodDump;
import com.openpojo.reflection.java.Java;
import com.openpojo.utils.dummypackage.Persistable;
import com.openpojo.utils.dummypackage.Person;
import com.openpojo.utils.dummypackage.level2.AnotherPerson;
import com.openpojo.utils.dummypackage.level2.level3.YetAnotherPerson;
import com.openpojo.utils.filter.LoggingPojoClassFilter;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.internal.bytecode.asm.SubClassDefinition.GENERATED_CLASS_POSTFIX;

/**
 * @author oshoukry
 */
public class PojoClassFactoryTest {
  private static final String DUMMY_PACKAGE = "com.openpojo.utils.dummypackage";
  private static final Class<?>[] DUMMY_PACKAGE_CLASSES = new Class<?>[] { Persistable.class, Person.class };
  private static final PojoClassFilter NOT_PERSON = pojoClass -> pojoClass.getClazz() != Person.class;
  private static final PojoClassFilter NOT_ANOTHER_PERSON = pojoClass -> pojoClass.getClazz() != AnotherPerson.class;

  /**
   * Test that the factory is able to create a pojoClass correctly mapping back to PojoClassFactoryTest.
   */
  @Test
  public void testGetPojoClass() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(this.getClass());
    Affirm.affirmNotNull(String.format("PojoClassFactory failed to create PojoClass for [%s]", this.getClass()), pojoClass);
    Affirm.affirmEquals(String.format("PojoClassFactory returned invalid meta-definition PojoClass for [%s]", this.getClass()),
        this.getClass(), pojoClass.getClazz());
  }

  /**
   * Test that the factory gets classes from a package correctly. The bare null filter, as 0.9.1 callers wrote it, still
   * compiles (javac warns that it passes a null array) and filters nothing.
   */
  @Test
  public void testGetPojoClasses() {
    List<PojoClass> pojoClasses = PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, null);
    Affirm.affirmNotNull(String.format("PojoClassFactory returned null list while getting list for package=[%s]",
        DUMMY_PACKAGE), pojoClasses);
    Affirm.affirmEquals(String.format("Classes added/removed from [%s]?", DUMMY_PACKAGE), 2, pojoClasses.size());
    for (Class<?> clazz : DUMMY_PACKAGE_CLASSES) {
      Affirm.affirmTrue(String.format("Unexpected class=[%s] retrieved from package=[%s], ", clazz, DUMMY_PACKAGE),
          pojoClasses.contains(PojoClassFactory.getPojoClass(clazz)));
    }
  }

  /**
   * Test that the factory utilizes pojo filter.
   */
  @Test
  public void testGetFilteredPojoClasses() {
    LoggingPojoClassFilter loggingPojoClassFilter = new LoggingPojoClassFilter();
    // Set Filter to reject all
    loggingPojoClassFilter.setReturnValue(false);

    List<PojoClass> pojoClasses = PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, loggingPojoClassFilter);
    Affirm.affirmNotNull(String.format(
        "PojoClassFactory returned null list while getting list for package=[%s] using filter=[%s] in filter out all mode!!",
        DUMMY_PACKAGE, loggingPojoClassFilter.getClass()), pojoClasses);

    Affirm.affirmEquals(String.format(
        "PojoClassFactory returned non-empty list for package=[%s] using filter=[%s] in filter out all mode!!",
        DUMMY_PACKAGE, loggingPojoClassFilter.getClass()), 0, pojoClasses.size());

    Affirm.affirmTrue(String.format(
        "Too few number of times filter was triggered while in filter-out all mode!! Classes removed from package=[%s] " +
            "found [%s]? expected at least 2 but was [%s]",
        DUMMY_PACKAGE, loggingPojoClassFilter
        .getPojoClassCallLogs(), loggingPojoClassFilter.getPojoClassCallLogs().size()), 2 <= loggingPojoClassFilter
        .getPojoClassCallLogs().size());

    // Set Filter to allow all
    loggingPojoClassFilter.setReturnValue(true);
    pojoClasses = PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, loggingPojoClassFilter);
    Affirm.affirmNotNull(String.format(
        "PojoClassFactory returned null for package=[%s] using filter=[%s] in allow all mode!!", DUMMY_PACKAGE,
        loggingPojoClassFilter.getClass()), pojoClasses);

    Affirm.affirmEquals(String.format("Wrong number of classes retrieved!! Classes added/removed from package=[%s]?",
        DUMMY_PACKAGE), 2, pojoClasses.size());
  }

  /**
   * Test getting classes from a hierarchy, with the bare null filter 0.9.1 callers wrote.
   */
  @Test
  public void testGetPojoClassesRecursively() {
    List<PojoClass> pojoClasses = PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE, null);
    Affirm.affirmEquals(pojoClasses.toString(), 4, pojoClasses.size());
  }

  @Test
  public void getPojoClassesOfAPackageNameReturnsEveryClassOfThePackage() {
    Assert.assertEquals(classes(Persistable.class, Person.class),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE)));
  }

  @Test
  public void getPojoClassesWithAnEmptyFilterArrayReturnsEveryClassOfThePackage() {
    Assert.assertEquals(classes(Persistable.class, Person.class),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, new PojoClassFilter[0])));
  }

  @Test
  public void getPojoClassesAppliesEveryFilter() {
    Assert.assertEquals(classes(Person.class),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, new FilterNonConcrete())));
    Assert.assertEquals(classes(Persistable.class),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, NOT_PERSON)));
    Assert.assertEquals(classes(),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, new FilterNonConcrete(), NOT_PERSON)));
  }

  @Test
  public void getPojoClassesTakesANullArrayAsNoFilter() {
    Assert.assertEquals(classes(Persistable.class, Person.class),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, (PojoClassFilter[]) null)));
  }

  @Test
  public void getPojoClassesSkipsANullFilter() {
    Assert.assertEquals(classes(Persistable.class, Person.class),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, (PojoClassFilter) null)));
    Assert.assertEquals(classes(Person.class),
        classesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE, null, new FilterNonConcrete(), null)));
  }

  @Test
  public void getPojoClassesRecursivelyWithNoFilterReturnsEveryClassOfThePackageTree() {
    Assert.assertEquals(classes(Persistable.class, Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE)));
  }

  @Test
  public void getPojoClassesRecursivelyAppliesEveryFilter() {
    Assert.assertEquals(classes(Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE, new FilterNonConcrete())));
    Assert.assertEquals(classes(Persistable.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE, NOT_PERSON)));
    Assert.assertEquals(classes(AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE, new FilterNonConcrete(), NOT_PERSON)));
  }

  @Test
  public void getPojoClassesRecursivelyTakesANullArrayAsNoFilter() {
    Assert.assertEquals(classes(Persistable.class, Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE, (PojoClassFilter[]) null)));
  }

  @Test
  public void getPojoClassesRecursivelySkipsANullFilter() {
    Assert.assertEquals(classes(Persistable.class, Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE, (PojoClassFilter) null)));
    Assert.assertEquals(classes(Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE, null, new FilterNonConcrete(), null)));
  }

  private static Set<Class<?>> classes(Class<?>... classes) {
    return new HashSet<Class<?>>(Arrays.asList(classes));
  }

  private static Set<Class<?>> classesOf(List<PojoClass> pojoClasses) {
    Set<Class<?>> classes = new HashSet<Class<?>>();
    for (PojoClass pojoClass : pojoClasses)
      Assert.assertTrue("listed twice: " + pojoClass, classes.add(pojoClass.getClazz()));
    return classes;
  }

  /**
   * Test getting classes by extending type (implementing interface, or extending abstract or another class), with the
   * bare null filter 0.9.1 callers wrote.
   */
  @Test
  public void testEnumerateClassesByExtendingType() {
    List<PojoClass> pojoClasses = PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class, null);
    Affirm.affirmEquals(pojoClasses.toString(), 3, pojoClasses.size());
  }

  @Test
  public void enumerateClassesByExtendingTypeWithNoFilterReturnsEverySubtypeInThePackageTree() {
    Assert.assertEquals(classes(Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class)));
  }

  @Test
  public void enumerateClassesByExtendingTypeAppliesEveryFilter() {
    Assert.assertEquals(classes(AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class, NOT_PERSON)));
    Assert.assertEquals(classes(Person.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class,
            NOT_ANOTHER_PERSON)));
    Assert.assertEquals(classes(YetAnotherPerson.class),
        classesOf(PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class, NOT_PERSON,
            NOT_ANOTHER_PERSON)));
  }

  @Test
  public void enumerateClassesByExtendingTypeTakesANullArrayAsNoFilter() {
    Assert.assertEquals(classes(Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class,
            (PojoClassFilter[]) null)));
  }

  @Test
  public void enumerateClassesByExtendingTypeSkipsANullFilter() {
    Assert.assertEquals(classes(Person.class, AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class,
            (PojoClassFilter) null)));
    Assert.assertEquals(classes(AnotherPerson.class, YetAnotherPerson.class),
        classesOf(PojoClassFactory.enumerateClassesByExtendingType(DUMMY_PACKAGE, Persistable.class, null, NOT_PERSON,
            null)));
  }

  @Test
  public void shouldGenerateAppropriateLinkErrorForInvalidASMGeneratedClasses() throws Exception {

    final SimpleClassLoader simpleClassLoader = new SimpleClassLoader();
    final String className = this.getClass().getPackage().getName() + ".AClassWithBadMethod" + GENERATED_CLASS_POSTFIX;

    final String classNameAsPath = className.replace(Java.PACKAGE_DELIMITER, Java.PATH_DELIMITER);
    final Class<?> clazz = simpleClassLoader.loadThisClass(AClassWithBadMethodDump.dump(classNameAsPath), className);

    Affirm.affirmNotNull("Failed to generate class!", clazz);

    try {
      PojoClassFactory.getPojoClass(clazz);
      Affirm.fail("Should have thrown RuntimeException");
    } catch (VerifyError expected) {
      expected.printStackTrace();
      Affirm.affirmEquals("Invalid Message in exception",
          "(class: " + classNameAsPath + ", " +
              "method: badMethod signature: ()V) Wrong return type in function",
          expected.getMessage());
    }
  }
}
