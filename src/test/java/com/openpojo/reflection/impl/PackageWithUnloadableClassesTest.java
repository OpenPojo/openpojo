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

package com.openpojo.reflection.impl;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.reflection.filters.FilterNestedClasses;
import com.openpojo.reflection.internal.impl.PojoPackageFactory;
import com.openpojo.reflection.internal.packageloader.UnloadableClasses;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.utils.unloadable.WithoutVendor;
import com.openpojo.utils.unloadable.nested.Outer;
import com.openpojo.utils.unloadable.shop.Auditable;
import com.openpojo.utils.unloadable.shop.Broken;
import com.openpojo.utils.unloadable.shop.Invoice;
import com.openpojo.utils.unloadable.shop.returns.Refund;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.GetterTester;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.startsWith;

/**
 * A package that holds classes which cannot be loaded (#294): one whose superclass is missing at run time, and one
 * with a field of a missing type. Enumerating the package returns the classes that load and warns of each of the
 * others; the first kind was left out without a word. The scan a validation run asks for notes them instead, so that
 * the run can fail with all of them.
 */
public class PackageWithUnloadableClassesTest {
  private static final String SHOP = Invoice.class.getPackage().getName();
  private static final String BROKEN = cannotBeLoaded(Broken.class);
  private static final String AUDITABLE = cannotBeLoaded(Auditable.class);
  private static final String REFUND = cannotBeLoaded(Refund.class);
  private static final String GOES_ON = ", so the scan of package [" + SHOP + "] goes on without it";

  private ClassLoader contextClassLoader;
  private SpyAppender warnings;

  @Before
  public void scanWithoutTheVendorTypes() {
    contextClassLoader = Thread.currentThread().getContextClassLoader();
    Thread.currentThread().setContextClassLoader(new WithoutVendor());
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    warnings = new SpyAppender();
    warnings.startCaptureForLogger(UnloadableClasses.class);
  }

  @After
  public void restoreTheContextClassLoaderAndTheLogger() {
    warnings.stopCaptureForLogger(UnloadableClasses.class);
    LoggerFactory.autoDetect();
    Thread.currentThread().setContextClassLoader(contextClassLoader);
  }

  @Test
  public void enumeratingAPackageReturnsTheClassesThatLoadAndWarnsOfEachOther() {
    Assert.assertEquals(names(Invoice.class), namesOf(PojoClassFactory.getPojoClasses(SHOP)));
    Assert.assertEquals(lines(AUDITABLE + GOES_ON, BROKEN + GOES_ON), warned());
  }

  @Test
  public void enumeratingRecursivelyWarnsOfThoseOfThePackagesUnderItToo() {
    Assert.assertEquals(names(Invoice.class), namesOf(PojoClassFactory.getPojoClassesRecursively(SHOP)));
    Assert.assertEquals(lines(AUDITABLE + GOES_ON, BROKEN + GOES_ON, REFUND + GOES_ON), warned());
  }

  @Test
  public void enumeratingByTypeReturnsTheClassesThatLoadAndWarnsOfEachOther() {
    Assert.assertEquals(names(Invoice.class),
        namesOf(PojoClassFactory.enumerateClassesByExtendingType(SHOP, Object.class)));
    Assert.assertEquals(lines(AUDITABLE + GOES_ON, BROKEN + GOES_ON, REFUND + GOES_ON), warned());
  }

  /**
   * The class nested in a class that cannot be loaded is left out with it, so a filter that asks about nesting is not
   * what ends the enumeration.
   */
  @Test
  public void aFilterThatAsksAboutNestingDoesNotEndTheEnumeration() {
    final String nested = Outer.class.getPackage().getName();
    Assert.assertEquals(names(), namesOf(PojoClassFactory.getPojoClasses(nested, new FilterNestedClasses())));
    Assert.assertEquals(2, warned().size());
    Assert.assertThat(warned().get(0), startsWith("Class [" + Outer.class.getName() + "] cannot be loaded: "));
    Assert.assertThat(warned().get(1), startsWith("Class [" + Outer.Inner.class.getName() + "] cannot be loaded: "));
  }

  @Test
  public void thePackageOfAClassReturnsTheClassesThatLoad() throws Exception {
    PojoClass invoice = PojoClassFactory.getPojoClass(
        Thread.currentThread().getContextClassLoader().loadClass(Invoice.class.getName()));
    Assert.assertEquals(names(Invoice.class), namesOf(invoice.getPackage().getPojoClasses()));
    Assert.assertEquals(lines(AUDITABLE + GOES_ON, BROKEN + GOES_ON), warned());
  }

  @Test
  public void theScanOfAValidationRunNotesEveryClassItCannotLoad() {
    UnloadableClasses unloadable = new UnloadableClasses();
    Assert.assertEquals(names(Invoice.class), namesOf(PojoPackageFactory.getPojoClasses(SHOP, null, unloadable)));
    try {
      unloadable.failIfAny(SHOP);
    } catch (ReflectionException expected) {
      Assert.assertEquals("Package [" + SHOP + "] has classes that cannot be loaded:\n  " + AUDITABLE + "\n  " + BROKEN,
          expected.getMessage());
      Assert.assertThat(expected.getCause(), instanceOf(NoClassDefFoundError.class));
      Assert.assertEquals(lines(), warned());
      return;
    }
    Assert.fail("The scan noted none of the classes it could not load");
  }

  @Test
  public void theRecursiveScanOfAValidationRunNotesThoseOfThePackagesUnderItToo() {
    UnloadableClasses unloadable = new UnloadableClasses();
    Assert.assertEquals(names(Invoice.class),
        namesOf(PojoPackageFactory.getPojoClassesRecursively(SHOP, null, unloadable)));
    try {
      unloadable.failIfAny(SHOP);
    } catch (ReflectionException expected) {
      Assert.assertEquals("Package [" + SHOP + "] has classes that cannot be loaded:\n  " + AUDITABLE + "\n  " + BROKEN
          + "\n  " + REFUND, expected.getMessage());
      return;
    }
    Assert.fail("The scan noted none of the classes it could not load");
  }

  @Test
  public void aFilterIsAskedAboutTheClassesThatLoadOnly() {
    final List<String> asked = new ArrayList<String>();
    UnloadableClasses unloadable = new UnloadableClasses();
    PojoPackageFactory.getPojoClassesRecursively(SHOP, pojoClass -> asked.add(pojoClass.getName()), unloadable);
    Assert.assertEquals(lines(Invoice.class.getName()), asked);
  }

  @Test
  public void aValidationRunOverThePackageFailsNamingEveryClassItCannotLoad() {
    Validator validator = ValidatorBuilder.create().with(new GetterTester()).build();
    try {
      validator.validate(SHOP);
    } catch (ReflectionException expected) {
      Assert.assertEquals("Package [" + SHOP + "] has classes that cannot be loaded:\n  " + AUDITABLE + "\n  " + BROKEN,
          expected.getMessage());
      Assert.assertEquals(lines(), warned());
      return;
    }
    Assert.fail("The run passed without the classes it could not load");
  }

  @Test
  public void aRecursiveValidationRunFailsNamingThoseOfThePackagesUnderItToo() {
    Validator validator = ValidatorBuilder.create().with(new GetterTester()).build();
    try {
      validator.validateRecursively(SHOP);
    } catch (ReflectionException expected) {
      Assert.assertEquals("Package [" + SHOP + "] has classes that cannot be loaded:\n  " + AUDITABLE + "\n  " + BROKEN
          + "\n  " + REFUND, expected.getMessage());
      return;
    }
    Assert.fail("The run passed without the classes it could not load");
  }

  /**
   * The filters keep nothing here, which alone would end the run with "No classes to validate".
   */
  @Test
  public void aValidationRunFailsForTheClassesItCannotLoadWhateverItsFilters() {
    Validator validator = ValidatorBuilder.create().with(new GetterTester()).build();
    try {
      validator.validate(SHOP, pojoClass -> false);
    } catch (ReflectionException expected) {
      Assert.assertEquals("Package [" + SHOP + "] has classes that cannot be loaded:\n  " + AUDITABLE + "\n  " + BROKEN,
          expected.getMessage());
      try {
        validator.validateRecursively(SHOP, pojoClass -> false);
      } catch (ReflectionException alsoExpected) {
        Assert.assertEquals("Package [" + SHOP + "] has classes that cannot be loaded:\n  " + AUDITABLE + "\n  "
            + BROKEN + "\n  " + REFUND, alsoExpected.getMessage());
        return;
      }
    }
    Assert.fail("The run did not fail for the classes it could not load");
  }

  @Test
  public void aValidationRunAppliesItsFiltersToTheClassesThatLoad() {
    Thread.currentThread().setContextClassLoader(contextClassLoader);
    Validator validator = ValidatorBuilder.create().with(new GetterTester()).build();
    Assert.assertEquals(names(Invoice.class),
        namesOf(validator.validate(SHOP, pojoClass -> pojoClass.getClazz() == Invoice.class)));
    Assert.assertEquals(names(Invoice.class, Refund.class), namesOf(validator.validateRecursively(SHOP,
        pojoClass -> pojoClass.getClazz() == Invoice.class || pojoClass.getClazz() == Refund.class)));
  }

  /**
   * A validator that checks accessors by their bytecode reads the class file of each class as its PojoClass is built.
   */
  @Test
  public void aClassThatFailsForAnotherReasonEndsTheScanWithThatFailure() {
    Thread.currentThread().setContextClassLoader(new WithoutVendor() {
      @Override
      public InputStream getResourceAsStream(String name) {
        return null;
      }
    });
    Validator validator = ValidatorBuilder.create().with(new GetterTester()).withAccessorsCheckedByBytecode().build();
    try {
      validator.validate(SHOP);
    } catch (ASMReadException expected) {
      Assert.assertThat(expected.getMessage(),
          startsWith("Cannot read the bytecode of [" + Invoice.class.getName() + "."));
      Assert.assertThat(expected.getMessage(), containsString("Cannot open [class " + Invoice.class.getName() + "]"));
      return;
    }
    Assert.fail("The run passed without the classes it could not read");
  }

  @Test
  public void withEveryTypePresentTheSamePackageIsScannedWhole() {
    Thread.currentThread().setContextClassLoader(contextClassLoader);
    Assert.assertEquals(names(Auditable.class, Broken.class, Invoice.class),
        namesOf(PojoClassFactory.getPojoClasses(SHOP)));
    Assert.assertEquals(names(Auditable.class, Broken.class, Invoice.class, Refund.class),
        namesOf(PojoClassFactory.getPojoClassesRecursively(SHOP)));
    Assert.assertEquals(lines(), warned());
  }

  /**
   * @return the line a scan has for the class, with the JVM's own words for what is missing: Java 11 names the type of
   * a field as {@code Lvendor/Money;}, later versions as {@code vendor/Money}.
   */
  private static String cannotBeLoaded(Class<?> clazz) {
    try {
      new WithoutVendor().loadClass(clazz.getName()).getDeclaredFields();
    } catch (ClassNotFoundException unexpected) {
      throw new AssertionError(unexpected);
    } catch (NoClassDefFoundError missing) {
      Assert.assertThat(missing.getMessage(), containsString("com/openpojo/utils/unloadable/vendor/"));
      return "Class [" + clazz.getName() + "] cannot be loaded: " + missing;
    }
    throw new AssertionError(clazz.getName() + " loads and its fields can be read without the vendor types");
  }

  private List<String> warned() {
    List<String> messages = new ArrayList<String>();
    for (LogEvent event : warnings.getEventsForLogger(UnloadableClasses.class)) {
      Assert.assertEquals(LogEvent.Priority.WARN, event.getPriority());
      messages.add(event.getMessage());
    }
    return messages;
  }

  private static List<String> lines(String... lines) {
    List<String> list = new ArrayList<String>();
    for (String line : lines)
      list.add(line);
    return list;
  }

  private static Set<String> names(Class<?>... classes) {
    Set<String> names = new TreeSet<String>();
    for (Class<?> clazz : classes)
      names.add(clazz.getName());
    return names;
  }

  private static Set<String> namesOf(List<PojoClass> pojoClasses) {
    Set<String> names = new TreeSet<String>();
    for (PojoClass pojoClass : pojoClasses)
      names.add(pojoClass.getName());
    return names;
  }
}
