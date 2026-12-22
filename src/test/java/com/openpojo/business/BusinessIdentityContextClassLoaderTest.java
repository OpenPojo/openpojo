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

package com.openpojo.business;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.Optional;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.JavaLogger;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.log.impl.SLF4JLogger;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * BusinessIdentity does not depend on the context class loader of the thread that calls it first (#292). Building a
 * class's PojoClass can log, and the first log call starts OpenPojo's logging for the life of its class loader; each
 * test here gives every class an OpenPojo of its own, so that its call is that first one.
 */
public class BusinessIdentityContextClassLoaderTest {
  private static final URL OPENPOJO = locationOf(BusinessIdentity.class);
  private static final URL THIS_TEST = locationOf(BusinessIdentityContextClassLoaderTest.class);
  private static final URL SLF4J = locationOf(org.slf4j.Logger.class);
  private static final URL LOG4J2_API = locationOf(org.apache.logging.log4j.Logger.class);
  private static final URL LOG4J2_CORE = locationOf(org.apache.logging.log4j.core.Logger.class);

  /**
   * Sees the JDK, and nothing of OpenPojo, this test or a logging library.
   */
  private static final ClassLoader JDK_ONLY = ClassLoader.getSystemClassLoader().getParent();

  /**
   * Nothing is logged while its PojoClass is built.
   */
  public static class Plain {
    @BusinessKey
    private final String id;
    private String nick;

    public Plain(String id) {
      this.id = id;
    }

    public String getNick() {
      return nick;
    }

    public void setNick(String nick) {
      this.nick = nick;
    }

    @Override
    public boolean equals(Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  /**
   * Its getter does not return the field's type, which is logged as a warning.
   */
  public static class OptionalGetter {
    @BusinessKey
    private final String id;
    private String nick;

    public OptionalGetter(String id) {
      this.id = id;
    }

    public Optional<String> getNick() {
      return Optional.ofNullable(nick);
    }

    public void setNick(String nick) {
      this.nick = nick;
    }

    @Override
    public boolean equals(Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  /**
   * A private method named after a field, and no getter: the method is passed over, which is logged for debugging.
   */
  public static class BareName {
    @BusinessKey
    private final String id;
    private long total;

    public BareName(String id) {
      this.id = id;
    }

    private long total() {
      return total;
    }

    public void add(long amount) {
      total = total() + amount;
    }

    @Override
    public boolean equals(Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  private static final Class<?>[] SHAPES = { Plain.class, OptionalGetter.class, BareName.class };

  private ClassLoader contextClassLoader;

  @Before
  public void rememberTheContextClassLoader() {
    contextClassLoader = Thread.currentThread().getContextClassLoader();
  }

  @After
  public void restoreTheContextClassLoader() {
    Thread.currentThread().setContextClassLoader(contextClassLoader);
  }

  /**
   * As in an executable jar, where a launcher puts OpenPojo and the application in a class loader of their own and
   * the threads of the common pool keep the system class loader as their context.
   */
  @Test
  public void worksWhenTheFirstCallIsOnAThreadWhoseContextClassLoaderCannotSeeOpenPojo() throws Exception {
    for (Class<?> shape : SHAPES) {
      URLClassLoader application = new URLClassLoader(new URL[] { OPENPOJO, THIS_TEST }, JDK_ONLY);
      try {
        Thread.currentThread().setContextClassLoader(JDK_ONLY);
        assertEqualWithEqualHashCodes(shape, application);
        Thread.currentThread().setContextClassLoader(application);
        assertEqualWithEqualHashCodes(shape, application);
      } finally {
        application.close();
      }
    }
  }

  /**
   * As in a container that holds OpenPojo in a folder its applications share, while each application brings SLF4J.
   */
  @Test
  public void worksWhenOnlyAChildOfOpenPojosClassLoaderSeesSLF4J() throws Exception {
    for (Class<?> shape : SHAPES) {
      URLClassLoader openPojo = new URLClassLoader(new URL[] { OPENPOJO }, JDK_ONLY);
      URLClassLoader application = new URLClassLoader(new URL[] { THIS_TEST, SLF4J }, openPojo);
      try {
        Thread.currentThread().setContextClassLoader(application);
        assertEqualWithEqualHashCodes(shape, application);
        assertEqualWithEqualHashCodes(shape, application);
      } finally {
        application.close();
        openPojo.close();
      }
    }
  }

  @Test
  public void worksWhenTheThreadHasNoContextClassLoader() throws Exception {
    for (Class<?> shape : SHAPES) {
      URLClassLoader application = new URLClassLoader(new URL[] { OPENPOJO, THIS_TEST }, JDK_ONLY);
      try {
        Thread.currentThread().setContextClassLoader(null);
        assertEqualWithEqualHashCodes(shape, application);
        assertEqualWithEqualHashCodes(shape, application);
      } finally {
        application.close();
      }
    }
  }

  /**
   * The context class loader is the one that runs this test, which has an OpenPojo of its own: its loggers are not
   * the loggers of the application's OpenPojo.
   */
  @Test
  public void worksWhenTheContextClassLoaderHoldsAnotherOpenPojo() throws Exception {
    for (Class<?> shape : SHAPES) {
      URLClassLoader application = new URLClassLoader(new URL[] { OPENPOJO, THIS_TEST }, JDK_ONLY);
      try {
        Thread.currentThread().setContextClassLoader(BusinessIdentity.class.getClassLoader());
        assertEqualWithEqualHashCodes(shape, application);
        assertEqualWithEqualHashCodes(shape, application);
      } finally {
        application.close();
      }
    }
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

  private static void assertEqualWithEqualHashCodes(Class<?> shape, ClassLoader application) throws Exception {
    Class<?> type = application.loadClass(shape.getName());
    Assert.assertNotSame("The application loads its own " + shape.getSimpleName(), shape, type);
    Object one = type.getConstructor(String.class).newInstance("a");
    Object other = type.getConstructor(String.class).newInstance("a");
    Assert.assertTrue(shape.getSimpleName() + ": two objects with the same key are equal", one.equals(other));
    Assert.assertEquals(shape.getSimpleName() + ": hash codes", one.hashCode(), other.hashCode());
  }

  private static URL locationOf(Class<?> type) {
    return type.getProtectionDomain().getCodeSource().getLocation();
  }
}
