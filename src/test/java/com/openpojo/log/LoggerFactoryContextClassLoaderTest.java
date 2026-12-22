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

package com.openpojo.log;

import java.net.URL;
import java.net.URLClassLoader;

import com.openpojo.log.impl.JavaLogger;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.log.impl.SLF4JLogger;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * The logger is chosen once, the first time OpenPojo logs, among the libraries that OpenPojo's own class loader
 * sees; the context class loader of the thread that logs first has no say (#292). Each test gives the factory an
 * OpenPojo of its own, so that its call is that first one.
 */
public class LoggerFactoryContextClassLoaderTest {
  private static final URL OPENPOJO = locationOf(LoggerFactory.class);
  private static final URL SLF4J = locationOf(org.slf4j.Logger.class);
  private static final URL LOG4J2_API = locationOf(org.apache.logging.log4j.Logger.class);
  private static final URL LOG4J2_CORE = locationOf(org.apache.logging.log4j.core.Logger.class);

  /**
   * Sees the JDK, and nothing of OpenPojo or a logging library.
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
  public void logsThroughSLF4JWhenOpenPojosClassLoaderSeesItAndTheContextClassLoaderDoesNot() throws Exception {
    assertLogsThrough(SLF4JLogger.class, JDK_ONLY, OPENPOJO, SLF4J);
  }

  @Test
  public void logsThroughLog4J2WhenOpenPojosClassLoaderSeesItAndTheContextClassLoaderDoesNot() throws Exception {
    assertLogsThrough(Log4J2Logger.class, JDK_ONLY, OPENPOJO, LOG4J2_API, LOG4J2_CORE);
  }

  @Test
  public void logsThroughSLF4JWhenOpenPojosClassLoaderSeesItAndTheThreadHasNoContextClassLoader() throws Exception {
    assertLogsThrough(SLF4JLogger.class, null, OPENPOJO, SLF4J);
  }

  /**
   * OpenPojo's SLF4J logger is compiled against SLF4J, so it can only use one that OpenPojo's own class loader sees.
   */
  @Test
  public void logsThroughJavaUtilLoggingWhenOnlyTheContextClassLoaderSeesSLF4J() throws Exception {
    URLClassLoader openPojo = new URLClassLoader(new URL[] { OPENPOJO }, JDK_ONLY);
    URLClassLoader application = new URLClassLoader(new URL[] { SLF4J }, openPojo);
    try {
      Thread.currentThread().setContextClassLoader(application);
      Assert.assertEquals(JavaLogger.class.getName(), nameOfTheLoggerOf(openPojo));
    } finally {
      application.close();
      openPojo.close();
    }
  }

  private static void assertLogsThrough(Class<?> expected, ClassLoader context, URL... openPojoAndItsLibraries)
      throws Exception {
    URLClassLoader openPojo = new URLClassLoader(openPojoAndItsLibraries, JDK_ONLY);
    try {
      Thread.currentThread().setContextClassLoader(context);
      Assert.assertEquals(expected.getName(), nameOfTheLoggerOf(openPojo));
    } finally {
      openPojo.close();
    }
  }

  private static String nameOfTheLoggerOf(ClassLoader openPojo) throws Exception {
    return openPojo.loadClass(LoggerFactory.class.getName()).getMethod("getLogger", String.class)
        .invoke(null, "category").getClass().getName();
  }

  private static URL locationOf(Class<?> type) {
    return type.getProtectionDomain().getCodeSource().getLocation();
  }
}
