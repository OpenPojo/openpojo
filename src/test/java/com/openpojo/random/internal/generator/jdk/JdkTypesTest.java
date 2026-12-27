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

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.regex.Matcher;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.random.internal.generator.jdk.sample.ABeanOfJdkTypes;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.registry.ServiceRegistrar;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assume;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

/**
 * Field types users put in beans must be made without the --add-opens flags the build gives its own tests: CI runs
 * this suite on JDK 17 and 27 without them.
 */
public class JdkTypesTest {
  private static final List<String> TYPES = Arrays.asList(
      "java.util.Optional", "java.util.OptionalInt", "java.util.OptionalLong", "java.util.OptionalDouble",
      "java.util.Currency", "java.util.regex.Pattern",
      "java.net.InetAddress", "java.net.Inet4Address", "java.net.Inet6Address", "java.net.InetSocketAddress",
      "java.net.SocketAddress",
      "java.nio.Buffer", "java.nio.ByteBuffer", "java.nio.CharBuffer", "java.nio.ShortBuffer", "java.nio.IntBuffer",
      "java.nio.LongBuffer", "java.nio.FloatBuffer", "java.nio.DoubleBuffer", "java.nio.charset.Charset",
      "java.io.InputStream", "java.io.OutputStream", "java.io.Reader", "java.io.Writer", "java.io.File",
      "java.time.Clock", "java.time.format.DateTimeFormatter",
      "java.text.Format", "java.text.NumberFormat", "java.text.DecimalFormat", "java.text.DateFormat",
      "java.text.SimpleDateFormat", "java.math.MathContext", "java.lang.Void",
      "java.lang.StackTraceElement", "java.lang.ThreadGroup",
      "java.util.TimerTask", "java.util.ResourceBundle", "java.text.Collator", "java.text.BreakIterator",
      "java.security.MessageDigest", "java.security.cert.Certificate", "java.lang.Process");

  @Test
  public void everyCommonJdkTypeIsMadeOfItsOwnType() throws ClassNotFoundException {
    final List<String> failures = new ArrayList<String>();
    for (final String name : TYPES) {
      final Class<?> type = Class.forName(name);
      try {
        for (int attempt = 0; attempt < 2; attempt++) {
          final Object value = RandomFactory.getRandomValue(type);
          if (type != Void.class && !type.isInstance(value))
            failures.add(name + " made [" + value + "]");
        }
      } catch (RuntimeException failure) {
        failures.add(name + " failed: " + failure);
      }
    }
    assertThat(String.valueOf(failures), failures, is(Collections.<String>emptyList()));
  }

  /**
   * A File was built through whichever of its one-argument constructors the JVM listed first, an order that can
   * change from one run to the next. Through File(URI) it refused the random http URI it got (#232), so a generator
   * makes it instead.
   */
  @Test
  public void aFileIsMadeByAGeneratorNotThroughOneOfItsConstructors() {
    final RandomGeneratorService service = ServiceRegistrar.getInstance().getRandomGeneratorService();
    assertThat(service.getRandomGeneratorByType(File.class), not(sameInstance(service.getDefaultRandomGenerator())));
  }

  @Test
  public void aRecordFieldTypeIsMadeOnJdk16AndLater() throws ClassNotFoundException {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 16);
    final Class<?> record = Class.forName("java.lang.Record");
    assertThat(record.isInstance(RandomFactory.getRandomValue(record)), is(true));
  }

  @Test
  public void aBeanWithJdkFieldTypesPassesTheGetterAndSetterTesters() {
    ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(ABeanOfJdkTypes.class));
  }

  @Test
  public void anOptionalHoldsAValueOfItsTypeArgument() {
    PojoField optional = null;
    for (final PojoField field : PojoClassFactory.getPojoClass(ABeanOfJdkTypes.class).getPojoFields())
      if (field.getName().equals("optional"))
        optional = field;
    assertThat("ABeanOfJdkTypes.optional", optional, notNullValue());
    assertThat(((Optional<?>) RandomFactory.getRandomValue(optional)).get(), instanceOf(Integer.class));
  }

  /**
   * CharBuffer is a CharSequence too; a setter that stores {@code toString()} relies on getting back a String.
   */
  @Test
  public void aCharSequenceIsAlwaysAString() {
    for (int attempt = 0; attempt < 50; attempt++) {
      RandomSource.reseed("a char sequence " + attempt);
      final Object value = RandomFactory.getRandomValue(CharSequence.class);
      assertThat("attempt " + attempt + " made " + value.getClass().getName(), value instanceof String, is(true));
    }
  }

  /**
   * Handler has a package-private constructor next to its protected one; its generated subclass, in a child loader,
   * can call only the protected one.
   */
  @Test
  public void anAbstractJdkClassIsBuiltThroughAConstructorItsSubclassCanCall() {
    final Object handler = InstanceFactory.getMostCompleteInstance(PojoClassFactory.getPojoClass(Handler.class));
    assertThat(handler instanceof Handler, is(true));
  }

  @Test
  public void aConstructorTheJdkWillNotOpenIsNotAccessible() {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 16);
    boolean anyAccessible = false;
    for (final PojoMethod constructor : PojoClassFactory.getPojoClass(Matcher.class).getPojoConstructors())
      anyAccessible |= constructor.isAccessible();
    assertThat(anyAccessible, is(false));
    for (final PojoMethod constructor : PojoClassFactory.getPojoClass(StringBuilder.class).getPojoConstructors())
      assertThat(constructor + " is public", constructor.isAccessible(), is(true));
  }

  /**
   * Matcher has only package-private constructors, in a package the build does not open to its tests; from JDK 16
   * the JDK refuses to open them.
   */
  @Test
  public void aJdkTypeWithNoConstructorOpenPojoCanCallAsksForAGenerator() {
    Assume.assumeTrue(JavaRuntime.featureVersion() >= 16);
    try {
      RandomFactory.getRandomValue(Matcher.class);
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("[java.util.regex.Matcher]"));
      assertThat(expected.getMessage(), containsString("RandomFactory.addRandomGenerator"));
      assertThat(expected.getMessage(), containsString("--add-opens java.base/java.util.regex=ALL-UNNAMED"));
      return;
    }
    fail("Matcher has no constructor OpenPojo can call, yet a value was made");
  }
}
