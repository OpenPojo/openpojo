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

package com.openpojo.reflection.internal.packageloader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.openpojo.log.utils.MessageFormatter;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.Java;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author oshoukry
 */
public class JARPackageLoaderTest {
  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  private final String packageName = "org.apache.log4j";
    private final String[] expectedSubPackagesNames = new String[]{
        packageName + ".chainsaw",
        packageName + ".config",
        packageName + ".helpers",
        packageName + ".jdbc",
        packageName + ".net",
        packageName + ".or",
        packageName + ".pattern",
        packageName + ".rewrite",
        packageName + ".spi",
        packageName + ".varia",
        packageName + ".xml"
    };

    private final String[] expectedClassesNames = new String[]{
        "org.apache.log4j.Appender",
        "org.apache.log4j.AppenderSkeleton",
        "org.apache.log4j.AsyncAppender",
        "org.apache.log4j.AsyncAppender$DiscardSummary",
        "org.apache.log4j.AsyncAppender$Dispatcher",
        "org.apache.log4j.BasicConfigurator",
        "org.apache.log4j.Category",
        "org.apache.log4j.CategoryKey",
        "org.apache.log4j.ConsoleAppender",
        "org.apache.log4j.ConsoleAppender$SystemErrStream",
        "org.apache.log4j.ConsoleAppender$SystemOutStream",
        "org.apache.log4j.DailyRollingFileAppender",
        "org.apache.log4j.DefaultCategoryFactory",
        "org.apache.log4j.DefaultThrowableRenderer",
        "org.apache.log4j.Dispatcher",
        "org.apache.log4j.EnhancedPatternLayout",
        "org.apache.log4j.EnhancedThrowableRenderer",
        "org.apache.log4j.FileAppender",
        "org.apache.log4j.HTMLLayout",
        "org.apache.log4j.Hierarchy",
        "org.apache.log4j.Layout",
        "org.apache.log4j.Level",
        "org.apache.log4j.LogMF",
        "org.apache.log4j.LogManager",
        "org.apache.log4j.LogSF",
        "org.apache.log4j.LogXF",
        "org.apache.log4j.Logger",
        "org.apache.log4j.MDC",
        "org.apache.log4j.NDC",
        "org.apache.log4j.NDC$DiagnosticContext",
        "org.apache.log4j.NameValue",
        "org.apache.log4j.NewAsyncAppender",
        "org.apache.log4j.NewAsyncAppender$Worker",
        "org.apache.log4j.PatternLayout",
        "org.apache.log4j.Priority",
        "org.apache.log4j.PropertyConfigurator",
        "org.apache.log4j.PropertyWatchdog",
        "org.apache.log4j.ProvisionNode",
        "org.apache.log4j.RollingCalendar",
        "org.apache.log4j.RollingFileAppender",
        "org.apache.log4j.SimpleLayout",
        "org.apache.log4j.SortedKeyEnumeration",
        "org.apache.log4j.TTCCLayout",
        "org.apache.log4j.WriterAppender"
    };

  @Before
  public void setUp() {
  }

  @Test
  public final void shouldGetJarSubPackages() {

    JARPackageLoader jarPackage = getJarPackageLoader(packageName);

    Set<String> subPackagesNames = jarPackage.getSubPackages();

    Affirm.affirmEquals(MessageFormatter.format("SubPackages added/removed to {0} found[{1}]?!", packageName, subPackagesNames)
        , expectedSubPackagesNames.length, subPackagesNames.size());

    for (String expectedPackageName : expectedSubPackagesNames) {
      Affirm.affirmTrue(MessageFormatter.format("Expected package[{0}] not found", expectedPackageName),
          subPackagesNames.contains(expectedPackageName));
    }
  }

  @Test
  public final void shouldGetJarSubClasses() {
    JARPackageLoader jarPackage = getJarPackageLoader(packageName);

    Set<String> classesNames = new LinkedHashSet<String>();
    for (Type type : jarPackage.getTypes()) {
      classesNames.add(((Class<?>) type).getName());
    }

    Affirm.affirmEquals(MessageFormatter.format("Classes added/removed to {0} found[{1}]?!", packageName, classesNames),
        expectedClassesNames.length, classesNames.size());

    for (String expectedClassName : expectedClassesNames) {
      Affirm.affirmTrue(MessageFormatter.format("Expected class[{0}] not found", expectedClassName),
          classesNames.contains(expectedClassName));
    }
  }

  @Test
  public void aJarThatFailsToReadFailsWhenAskedForItsClasses() throws IOException {
    URL url = brokenJar();
    JARPackageLoader jarPackage = new JARPackageLoader(url, "com.example");

    try {
      jarPackage.getTypes();
      Assert.fail("Should have thrown, the jar cannot be read");
    } catch (ReflectionException expected) {
      assertNames(url, expected);
    }
  }

  @Test
  public void aJarThatFailsToReadFailsWhenAskedForItsSubPackages() throws IOException {
    URL url = brokenJar();
    JARPackageLoader jarPackage = new JARPackageLoader(url, "com.example");

    try {
      jarPackage.getSubPackages();
      Assert.fail("Should have thrown, the jar cannot be read");
    } catch (ReflectionException expected) {
      assertNames(url, expected);
    }
  }

  /**
   * As when a build rewrites a jar the class loader has already opened.
   */
  @Test
  public void aScanOfAPackageInAJarThatFailsToOpenFails() throws IOException {
    URL url = brokenJar();

    assertNames(url, scanFailure(url, false));
    assertNames(url, scanFailure(url, true));
  }

  /**
   * The comment of the entry is not UTF-8: JDK 11 opens such a jar and fails when it lists the entry, JDK 21 refuses to
   * open it.
   */
  @Test
  public void aScanOfAPackageInAJarWhoseEntriesFailToListFails() throws IOException {
    File jar = folder.newFile("half-read.jar");
    ZipOutputStream out = new ZipOutputStream(new FileOutputStream(jar), Charset.forName("ISO-8859-1"));
    try {
      ZipEntry entry = new ZipEntry("com/example/Sample.class");
      entry.setComment("Caf\u00e9");
      out.putNextEntry(entry);
      out.closeEntry();
    } finally {
      out.close();
    }
    URL url = new URL("jar:" + jar.toURI() + "!/");

    assertNames(url, scanFailure(url, false));
    assertNames(url, scanFailure(url, true));
  }

  private static ReflectionException scanFailure(final URL url, boolean recursively) {
    ClassLoader original = Thread.currentThread().getContextClassLoader();
    Thread.currentThread().setContextClassLoader(new ClassLoader(original) {
      @Override
      public Enumeration<URL> getResources(String name) {
        return Collections.enumeration(Collections.singleton(url));
      }
    });
    try {
      if (recursively)
        PojoClassFactory.getPojoClassesRecursively("com.example");
      else
        PojoClassFactory.getPojoClasses("com.example");
    } catch (ReflectionException expected) {
      return expected;
    } finally {
      Thread.currentThread().setContextClassLoader(original);
    }
    throw new AssertionError("Should have thrown, the jar cannot be read");
  }

  private URL brokenJar() throws IOException {
    return new URL("jar:" + folder.newFile("broken.jar").toURI() + "!/com/example");
  }

  private static void assertNames(URL url, ReflectionException failure) {
    Assert.assertNotNull(failure.getCause());
    Assert.assertEquals("Failed to load entries from: [" + url + "], " + failure.getCause(), failure.getMessage());
  }

  private JARPackageLoader getJarPackageLoader(final String packageName) {
    Enumeration<URL> resources = null;
    try {
      resources = Thread.currentThread().getContextClassLoader().getResources(
          packageName.replace(Java.PACKAGE_DELIMITER, Java.PATH_DELIMITER));
    } catch (IOException e) {
      Affirm.fail(MessageFormatter.format("Failed to get resources for package[{0}] got exception[{1}]", packageName, e));
    }
    URL resource = resources.nextElement();

    Affirm.affirmEquals(MessageFormatter.format("[{0}] not located in a jar file!!", packageName), "jar", resource.getProtocol());

    return new JARPackageLoader(resource, packageName);
  }

}
