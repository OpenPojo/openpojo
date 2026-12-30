/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

package com.openpojo.reflection.internal.packageloader;

import java.io.File;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.utils.modulepath.DepotModule;
import com.openpojo.utils.modulepath.ModuleConfiguration;
import com.openpojo.utils.modulepath.depot.model.Crate;
import com.openpojo.utils.modulepath.depot.model.inner.Label;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Lists the {@code depot} module's main code where it is a folder and where it is a jar, without starting a JVM on
 * it: the classes it names are those the test class path has too.
 */
public class ModuleClassesTest {
  private static final String DEPOT_PACKAGE = DepotModule.MODEL_PACKAGE.substring(0,
      DepotModule.MODEL_PACKAGE.lastIndexOf('.'));

  @Rule
  public final TemporaryFolder folder = new TemporaryFolder();

  @Test
  public void theClassesOfAModuleFolderAreFoundByTheirPackage() throws Exception {
    ModuleClasses classes = ModuleClasses.in(theDepotAsAFolder());

    Assert.assertEquals(setOf(Crate.class), classes.getTypesInPackage(DepotModule.MODEL_PACKAGE));
    Assert.assertEquals(setOf(Label.class), classes.getTypesInPackage(DepotModule.INNER_PACKAGE));
  }

  @Test
  public void theClassesOfAModuleJarWithoutFolderEntriesAreFoundByTheirPackage() throws Exception {
    ModuleClasses classes = ModuleClasses.in(theDepotAsAJar());

    Assert.assertEquals(setOf(Crate.class), classes.getTypesInPackage(DepotModule.MODEL_PACKAGE));
    Assert.assertEquals(setOf(Label.class), classes.getTypesInPackage(DepotModule.INNER_PACKAGE));
  }

  @Test
  public void aPackageWithoutAClassOfItsOwnHasNoTypes() throws Exception {
    Assert.assertEquals(Collections.emptySet(), ModuleClasses.in(theDepotAsAFolder()).getTypesInPackage(DEPOT_PACKAGE));
  }

  @Test
  public void aModuleHasThePackagesOfItsClassesAndThoseAboveThem() throws Exception {
    ModuleClasses classes = ModuleClasses.in(theDepotAsAFolder());

    Assert.assertTrue(classes.hasPackage(DepotModule.INNER_PACKAGE));
    Assert.assertTrue(classes.hasPackage(DepotModule.MODEL_PACKAGE));
    Assert.assertTrue(classes.hasPackage(DEPOT_PACKAGE));
  }

  @Test
  public void aModuleDoesNotHaveAPackageWhoseNameOnlyStartsTheNameOfOneOfItsOwn() throws Exception {
    ModuleClasses classes = ModuleClasses.in(theDepotAsAFolder());
    String startOfTheModelPackage = DepotModule.MODEL_PACKAGE.substring(0, DepotModule.MODEL_PACKAGE.length() - 1);

    Assert.assertFalse(classes.hasPackage(startOfTheModelPackage));
    Assert.assertFalse(classes.hasPackage(DepotModule.INNER_PACKAGE + ".deeper"));
  }

  @Test
  public void thePackagesDirectlyUnderAPackageAreItsSubPackages() throws Exception {
    ModuleClasses classes = ModuleClasses.in(theDepotAsAFolder());

    Assert.assertEquals(Collections.singleton(DepotModule.MODEL_PACKAGE), classes.getSubPackagesFor(DEPOT_PACKAGE));
    Assert.assertEquals(Collections.singleton(DepotModule.INNER_PACKAGE),
        classes.getSubPackagesFor(DepotModule.MODEL_PACKAGE));
    Assert.assertEquals(Collections.emptySet(), classes.getSubPackagesFor(DepotModule.INNER_PACKAGE));
  }

  @Test
  public void theModulesOfTheRuntimeImageAreNotListed() throws Exception {
    modulesNeedJava9();

    ModuleClasses classes = ModuleClasses.in(ModuleConfiguration.ofTheBootLayer());

    Assert.assertFalse(classes.hasPackage("java.lang"));
    Assert.assertEquals(Collections.emptySet(), classes.getTypesInPackage("java.lang"));
  }

  /**
   * The reader a configuration holds for a module jar cannot read a folder, as the JVM's reader of a patched module
   * cannot list a patch folder that does not exist.
   */
  @Test
  public void aModuleWhoseReaderThrowsIsListedFromItsOwnLocation() throws Exception {
    ModuleClasses classes = ModuleClasses.in(theDepotWhoseJarBecameAFolder());

    Assert.assertEquals(setOf(Crate.class), classes.getTypesInPackage(DepotModule.MODEL_PACKAGE));
    Assert.assertEquals(setOf(Label.class), classes.getTypesInPackage(DepotModule.INNER_PACKAGE));
  }

  @Test
  public void aModuleListedFromItsOwnLocationIsWarnedOfOnce() throws Exception {
    Object configuration = theDepotWhoseJarBecameAFolder();
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(ModuleClasses.class);
    List<LogEvent> events;
    try {
      ModuleClasses.in(configuration);
      events = spyAppender.getEventsForLogger(ModuleClasses.class);
    } finally {
      spyAppender.stopCaptureForLogger(ModuleClasses.class);
      LoggerFactory.autoDetect();
    }

    Assert.assertEquals(1, events.size());
    Assert.assertEquals(LogEvent.Priority.WARN, events.get(0).getPriority());
    assertThat(events.get(0).getMessage(), startsWith("Module [" + DepotModule.NAME + "] is listed without its patch,"
        + " a class that only the patch holds can be left out: java.lang.module.ModuleReference.open() threw "));
  }

  @Test
  public void aModuleWhoseJarIsGoneFailsTheListingAndIsNamed() throws Exception {
    modulesNeedJava9();
    File jar = DepotModule.writeMainCodeAsJarTo(folder.newFolder());
    Object configuration = ModuleConfiguration.of(DepotModule.NAME, jar);
    Assert.assertTrue(jar.delete());

    try {
      ModuleClasses.in(configuration);
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), startsWith("Failed to list the classes of module [" + DepotModule.NAME
          + "], java.lang.module.ModuleReference.open() threw "));
      assertThat(expected.getMessage(), containsString(jar.getName()));
      Assert.assertNotNull(expected.getCause().getCause());
      Assert.assertEquals(1, expected.getSuppressed().length);
      assertThat(expected.getSuppressed()[0].getMessage(), startsWith("There is no module [" + DepotModule.NAME
          + "] at [file:"));
      assertThat(expected.getSuppressed()[0].getMessage(), containsString(jar.getName()));
      return;
    }
    Assert.fail("Expected a ReflectionException: the module's jar is gone.");
  }

  @Test
  public void aMethodThisJvmDoesNotHaveCannotBeCalled() {
    try {
      ModuleClasses.call("java.lang.module.NoSuchType", "name", null);
    } catch (ReflectionException expected) {
      Assert.assertEquals("java.lang.module.NoSuchType.name() cannot be called: "
          + "java.lang.ClassNotFoundException: java.lang.module.NoSuchType", expected.getMessage());
      Assert.assertEquals(ClassNotFoundException.class, expected.getCause().getClass());
      return;
    }
    Assert.fail("Expected a ReflectionException: there is no such type.");
  }

  @Test
  public void theModulesTheJvmStartedWithAreListedOnce() {
    Assert.assertSame(ModuleClasses.ofTheBootLayer(), ModuleClasses.ofTheBootLayer());
  }

  @Test
  public void theModulesTheTestJvmStartedWithAreTheJdksOwn() {
    Assert.assertFalse(ModuleClasses.ofTheBootLayer().hasPackage("java.lang"));
    Assert.assertFalse(ModuleClasses.ofTheBootLayer().hasPackage("com.openpojo"));
  }

  private Object theDepotAsAFolder() throws Exception {
    modulesNeedJava9();
    return ModuleConfiguration.of(DepotModule.NAME, DepotModule.writeMainCodeTo(folder.newFolder()));
  }

  private Object theDepotAsAJar() throws Exception {
    modulesNeedJava9();
    return ModuleConfiguration.of(DepotModule.NAME, DepotModule.writeMainCodeAsJarTo(folder.newFolder()));
  }

  private Object theDepotWhoseJarBecameAFolder() throws Exception {
    modulesNeedJava9();
    File jar = DepotModule.writeMainCodeAsJarTo(folder.newFolder());
    Object configuration = ModuleConfiguration.of(DepotModule.NAME, jar);
    Assert.assertTrue(jar.delete());
    DepotModule.writeMainCodeTo(jar);
    return configuration;
  }

  private static void modulesNeedJava9() {
    Assume.assumeTrue("Modules need Java 9.", JavaRuntime.featureVersion() >= 9);
  }

  private static Set<Type> setOf(Type... types) {
    return new HashSet<Type>(Arrays.asList(types));
  }
}
