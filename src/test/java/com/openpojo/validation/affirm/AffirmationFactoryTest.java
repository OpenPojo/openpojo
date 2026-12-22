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

import org.junit.Assert;
import org.junit.Test;

/**
 * The assertion library is chosen once, when the factory is first used; each test gives the factory an OpenPojo of
 * its own, so that its call is that first use.
 */
public class AffirmationFactoryTest {
  private static final URL OPENPOJO = locationOf(AffirmationFactory.class);
  private static final URL JUNIT = locationOf(org.junit.Assert.class);

  /**
   * Sees the JDK, and nothing of OpenPojo or JUnit.
   */
  private static final ClassLoader JDK_ONLY = ClassLoader.getSystemClassLoader().getParent();

  @Test
  public void choosesJUnitWhenTheThreadHasNoContextClassLoader() throws Exception {
    Assert.assertEquals(JUnitAssertAffirmation.class.getName(), affirmationChosenUnder(null, OPENPOJO, JUNIT));
  }

  @Test
  public void choosesJavaAssertionsWhenTheContextClassLoaderCannotSeeJUnit() throws Exception {
    Assert.assertEquals(JavaAssertionAffirmation.class.getName(), affirmationChosenUnder(JDK_ONLY, OPENPOJO, JUNIT));
  }

  private static String affirmationChosenUnder(ClassLoader contextClassLoader, URL... openPojoAndItsLibraries)
      throws Exception {
    Thread thread = Thread.currentThread();
    ClassLoader original = thread.getContextClassLoader();
    URLClassLoader openPojo = new URLClassLoader(openPojoAndItsLibraries, JDK_ONLY);
    thread.setContextClassLoader(contextClassLoader);
    try {
      Class<?> factory = openPojo.loadClass(AffirmationFactory.class.getName());
      Object instance = factory.getMethod("getInstance").invoke(null);
      return factory.getMethod("getAffirmation").invoke(instance).getClass().getName();
    } finally {
      thread.setContextClassLoader(original);
      openPojo.close();
    }
  }

  private static URL locationOf(Class<?> type) {
    return type.getProtectionDomain().getCodeSource().getLocation();
  }
}
