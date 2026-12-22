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

package com.openpojo.validation.affirm;

import java.net.URL;
import java.net.URLClassLoader;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * The assertion library is chosen once, when the factory is first used, among the libraries that OpenPojo's own
 * class loader sees; the context class loader of the thread that uses it first has no say (#292). Each test gives the
 * factory an OpenPojo of its own, so that its call is that first use.
 */
public class AffirmationFactoryTest {
  private static final URL OPENPOJO = locationOf(AffirmationFactory.class);
  private static final URL JUNIT = locationOf(org.junit.Assert.class);
  private static final URL TESTNG = locationOf(org.testng.Assert.class);

  /**
   * Sees the JDK, and nothing of OpenPojo, JUnit or TestNG.
   */
  private static final ClassLoader JDK_ONLY = ClassLoader.getSystemClassLoader().getParent();

  private ClassLoader contextClassLoader;

  @Before
  public void rememberTheContextClassLoader() {
    contextClassLoader = Thread.currentThread().getContextClassLoader();
  }

  @After
  public void restoreTheContextClassLoader() {
    Thread.currentThread().setContextClassLoader(contextClassLoader);
  }

  @Test
  public void choosesJUnitWhenTheThreadHasNoContextClassLoader() throws Exception {
    assertChooses(JUnitAssertAffirmation.class, null, OPENPOJO, JUNIT);
  }

  @Test
  public void choosesJUnitWhenOpenPojosClassLoaderSeesItAndTheContextClassLoaderDoesNot() throws Exception {
    assertChooses(JUnitAssertAffirmation.class, JDK_ONLY, OPENPOJO, JUNIT);
  }

  @Test
  public void choosesTestNGWhenOpenPojosClassLoaderSeesItAndTheContextClassLoaderDoesNot() throws Exception {
    assertChooses(TestNGAssertAffirmation.class, JDK_ONLY, OPENPOJO, TESTNG);
  }

  /**
   * OpenPojo's JUnit and TestNG affirmations are compiled against those libraries, so each can only use one that
   * OpenPojo's own class loader sees.
   */
  @Test
  public void choosesJavaAssertionsWhenOnlyTheContextClassLoaderSeesJUnitAndTestNG() throws Exception {
    URLClassLoader openPojo = new URLClassLoader(new URL[] { OPENPOJO }, JDK_ONLY);
    URLClassLoader application = new URLClassLoader(new URL[] { JUNIT, TESTNG }, openPojo);
    try {
      Thread.currentThread().setContextClassLoader(application);
      Assert.assertEquals(JavaAssertionAffirmation.class.getName(), nameOfTheAffirmationOf(openPojo));
    } finally {
      application.close();
      openPojo.close();
    }
  }

  private static void assertChooses(Class<?> expected, ClassLoader context, URL... openPojoAndItsLibraries)
      throws Exception {
    URLClassLoader openPojo = new URLClassLoader(openPojoAndItsLibraries, JDK_ONLY);
    try {
      Thread.currentThread().setContextClassLoader(context);
      Assert.assertEquals(expected.getName(), nameOfTheAffirmationOf(openPojo));
    } finally {
      openPojo.close();
    }
  }

  private static String nameOfTheAffirmationOf(ClassLoader openPojo) throws Exception {
    Class<?> factory = openPojo.loadClass(AffirmationFactory.class.getName());
    Object instance = factory.getMethod("getInstance").invoke(null);
    return factory.getMethod("getAffirmation").invoke(instance).getClass().getName();
  }

  private static URL locationOf(Class<?> type) {
    return type.getProtectionDomain().getCodeSource().getLocation();
  }
}
