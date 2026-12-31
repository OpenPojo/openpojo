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

package com.openpojo.random.internal.generator.jdk;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.random.internal.generator.jdk.sample.ABeanBuiltFromAFileTime;
import com.openpojo.random.internal.generator.jdk.sample.ABeanWithAFileTime;
import com.openpojo.random.internal.generator.jdk.sample.ABeanWithAZipFile;
import com.openpojo.random.internal.generator.jdk.sample.FileTimeRandomGenerator;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assume;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

/**
 * The field types the guide to newer JDKs (docs/pages/guides/newer-jdks.md) says still need a RandomGenerator of
 * your own: CI runs this suite on JDK 17 and 27 without the --add-opens flags the build gives its own tests.
 */
public class JdkTypesNeedingAGeneratorTest {
  /**
   * JDK types the guide names whose constructors the JDK keeps OpenPojo from calling from JDK 16 on.
   */
  private static final List<String> NOT_MADE_FROM_JDK_16 = Arrays.asList(
      "java.nio.file.attribute.FileTime", "java.util.regex.Matcher", "java.util.logging.Level",
      "java.util.logging.Logger", "java.time.temporal.ValueRange", "java.time.zone.ZoneRules",
      "java.time.chrono.JapaneseDate", "java.time.chrono.MinguoDate", "java.time.chrono.ThaiBuddhistDate",
      "java.lang.Package", "java.net.NetworkInterface", "java.security.KeyStore");

  /**
   * JDK types the guide names whose constructors refuse the random arguments they get, on every JDK.
   */
  private static final List<String> REFUSING_RANDOM_ARGUMENTS = Arrays.asList(
      "java.util.zip.ZipFile", "java.util.jar.JarFile", "java.util.zip.GZIPInputStream", "java.io.RandomAccessFile");

  /**
   * Below JDK 16 every listed type is made. From JDK 16 the build opens java.lang to its own tests, so
   * java.lang.Package shows the flag working; CI's no-opens legs check it without the flag too.
   */
  @Test
  public void theJdkTypesTheGuideNamesAreMadeFromJdk16OnlyWithTheirPackageOpened() throws ClassNotFoundException {
    final List<String> failures = new ArrayList<String>();
    for (final String name : NOT_MADE_FROM_JDK_16) {
      final Class<?> type = Class.forName(name);
      if (JavaRuntime.featureVersion() < 16 || anyConstructorIsAccessible(type)) {
        try {
          final Object value = RandomFactory.getRandomValue(type);
          if (!type.isInstance(value))
            failures.add(name + " made [" + value + "]");
        } catch (ReflectionException notMade) {
          failures.add(name + " was not made: " + notMade.getMessage());
        }
        continue;
      }
      try {
        RandomFactory.getRandomValue(type);
        failures.add(name + " was made");
      } catch (ReflectionException expected) {
        final String message = expected.getMessage();
        if (!message.contains("[" + name + "]") || !message.contains("RandomFactory.addRandomGenerator")
            || !message.contains(Accessibility.addOpensFlag(type)))
          failures.add(name + " failed with [" + message + "]");
      }
    }
    assertThat(String.valueOf(failures), failures, is(Collections.<String>emptyList()));
  }

  /**
   * The constructor may also be stopped by one of its arguments, so the failure is checked for the type and what
   * threw, not for the constructor itself.
   */
  @Test
  public void theJdkTypesTheGuideNamesRefuseRandomArgumentsOnEveryJdk() throws ClassNotFoundException {
    final List<String> failures = new ArrayList<String>();
    for (final String name : REFUSING_RANDOM_ARGUMENTS) {
      try {
        RandomFactory.getRandomValue(Class.forName(name));
        failures.add(name + " was made");
      } catch (ReflectionException expected) {
        final String report = stackTrace(expected);
        if (!expected.getMessage().contains(name) || !report.contains("] threw "))
          failures.add(name + " failed with [" + report + "]");
      }
    }
    assertThat(String.valueOf(failures), failures, is(Collections.<String>emptyList()));
  }

  /**
   * CountDownLatch(int) refuses a negative count, so it is made for some seeds and not for others.
   */
  @Test
  public void aConstructorThatChecksItsArgumentsRefusesThemForSomeSeeds() {
    int made = 0;
    int refused = 0;
    for (int attempt = 0; attempt < 64; attempt++) {
      RandomSource.reseed("a count down latch " + attempt);
      try {
        RandomFactory.getRandomValue(CountDownLatch.class);
        made++;
      } catch (ReflectionException expected) {
        assertThat(expected.getMessage(), containsString("java.util.concurrent.CountDownLatch(int)] threw "));
        refused++;
      }
    }
    assertThat("made " + made + ", refused " + refused, made > 0 && refused > 0, is(true));
  }

  @Test
  public void aBeanWithSuchAFieldFailsNamingTheTypeTheGeneratorAndTheFlag() {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 16);
    Assume.assumeTrue(!anyConstructorIsAccessible(FileTime.class));
    try {
      ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(ABeanWithAFileTime.class));
    } catch (Throwable expected) {
      final String report = stackTrace(expected);
      assertThat(report, containsString("[java.nio.file.attribute.FileTime]"));
      assertThat(report, containsString("RandomFactory.addRandomGenerator"));
      assertThat(report, containsString("--add-opens java.base/java.nio.file.attribute=ALL-UNNAMED"));
      return;
    }
    fail("The JDK keeps OpenPojo from making a FileTime, yet the bean passed");
  }

  @Test
  public void aBeanWhoseConstructorTakesSuchATypeFailsTheSameWay() {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 16);
    Assume.assumeTrue(!anyConstructorIsAccessible(FileTime.class));
    try {
      ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(ABeanBuiltFromAFileTime.class));
    } catch (Throwable expected) {
      final String report = stackTrace(expected);
      assertThat(report, containsString("[java.nio.file.attribute.FileTime]"));
      assertThat(report, containsString("RandomFactory.addRandomGenerator"));
      assertThat(report, containsString("--add-opens java.base/java.nio.file.attribute=ALL-UNNAMED"));
      return;
    }
    fail("The JDK keeps OpenPojo from making the FileTime the constructor takes, yet the bean passed");
  }

  @Test
  public void aRegisteredGeneratorMakesThatFieldWithoutFlags() {
    ValidatorBuilder.create().with(new GetterTester(), new SetterTester())
        .withRandomGenerator(new FileTimeRandomGenerator()).build()
        .validate(PojoClassFactory.getPojoClass(ABeanWithAFileTime.class));
  }

  @Test
  public void aBeanWithAFieldWhoseConstructorRefusesRandomArgumentsFailsOnEveryJdk() {
    try {
      ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(ABeanWithAZipFile.class));
    } catch (Throwable expected) {
      final String report = stackTrace(expected);
      assertThat(report, containsString("java.util.zip.ZipFile"));
      assertThat(report, containsString("] threw "));
      return;
    }
    fail("No ZipFile can be made from random arguments, yet the bean passed");
  }

  private static boolean anyConstructorIsAccessible(Class<?> type) {
    for (final PojoMethod constructor : PojoClassFactory.getPojoClass(type).getPojoConstructors())
      if (constructor.isAccessible())
        return true;
    return false;
  }

  private static String stackTrace(Throwable thrown) {
    final StringWriter text = new StringWriter();
    thrown.printStackTrace(new PrintWriter(text));
    return text.toString();
  }
}
