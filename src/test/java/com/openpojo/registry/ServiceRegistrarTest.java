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

package com.openpojo.registry;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.impl.UUIDRandomGenerator;
import com.openpojo.random.internal.service.DefaultRandomGeneratorService;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Before;
import org.junit.Test;

public class ServiceRegistrarTest {

  private final String[] expectedDefaultTypeNames = new String[] {
      // @formatter:off
            "java.awt.image.BufferedImage"
            ,"java.lang.Boolean"
            ,"java.lang.Byte"
            ,"java.lang.Character"
            ,"java.lang.Class"
            ,"java.lang.Double"
            ,"java.lang.Enum"
            ,"java.lang.Float"
            ,"java.lang.Integer"
            ,"java.lang.Long"
            ,"java.lang.Object"
            ,"java.lang.Short"
            ,"java.lang.String"

            ,"java.math.BigDecimal"
            ,"java.math.BigInteger"

            ,"java.sql.Timestamp"

            ,"java.time.Duration"
            ,"java.time.Instant" // jdk8
            ,"java.time.LocalDate"
            ,"java.time.LocalDateTime"
            ,"java.time.LocalTime"
            ,"java.time.MonthDay"
            ,"java.time.OffsetDateTime"
            ,"java.time.OffsetTime"
            ,"java.time.Period"
            ,"java.time.Year"
            ,"java.time.YearMonth"
            ,"java.time.ZoneOffset"
            ,"java.time.ZonedDateTime" // jdk8
            ,"java.time.ZoneId" // jdk8

            ,"java.util.AbstractCollection"
            ,"java.util.AbstractList"
            ,"java.util.AbstractMap"
            ,"java.util.AbstractQueue"
            ,"java.util.AbstractSequentialList"
            ,"java.util.AbstractSet"
            ,"java.util.ArrayDeque" // jdk6
            ,"java.util.ArrayList"
            ,"java.util.Calendar"
            ,"java.util.Collection"
            ,"java.util.Date"
            ,"java.util.Deque"
            ,"java.util.EnumMap"
            ,"java.util.EnumSet"
            ,"java.util.HashMap"
            ,"java.util.HashSet"
            ,"java.util.Hashtable"
            ,"java.util.IdentityHashMap"
            ,"java.util.LinkedHashMap"
            ,"java.util.LinkedHashSet"
            ,"java.util.LinkedList"
            ,"java.util.List"
            ,"java.util.Map"
            ,"java.util.NavigableMap" // jdk6
            ,"java.util.NavigableSet" // jdk6
            ,"java.util.PriorityQueue"
            ,"java.util.Queue"
            ,"java.util.Set"
            ,"java.util.SortedMap"
            ,"java.util.Stack"
            ,"java.util.SortedSet"
            ,"java.util.TimeZone"
            ,"java.util.TreeMap"
            ,"java.util.TreeSet"
            ,"java.net.URI"
            ,"java.net.URL"
            ,"java.util.UUID"
            ,"java.util.Vector"
            ,"java.util.WeakHashMap"
            ,"java.util.concurrent.ArrayBlockingQueue"
            ,"java.util.concurrent.BlockingQueue"
            ,"java.util.concurrent.BlockingDeque"
            ,"java.util.concurrent.ConcurrentHashMap"
            ,"java.util.concurrent.ConcurrentLinkedDeque"
            ,"java.util.concurrent.ConcurrentLinkedQueue"
            ,"java.util.concurrent.ConcurrentMap"
            ,"java.util.concurrent.ConcurrentSkipListSet"
            ,"java.util.concurrent.CopyOnWriteArrayList"
            ,"java.util.concurrent.CopyOnWriteArraySet"
            ,"java.util.concurrent.DelayQueue"
            ,"java.util.concurrent.LinkedBlockingDeque"
            ,"java.util.concurrent.LinkedBlockingQueue"
            ,"java.util.concurrent.LinkedTransferQueue"
            ,"java.util.concurrent.PriorityBlockingQueue"
            ,"java.util.concurrent.SynchronousQueue"
            ,"java.util.concurrent.TransferQueue"

            // A File's constructors want a file path or a file: URI (#232)
            ,"java.io.File"

            // JDK types with no public constructor, and abstract ones (#194)
            ,"java.lang.CharSequence"
            ,"java.io.ByteArrayInputStream"
            ,"java.io.ByteArrayOutputStream"
            ,"java.io.InputStream"
            ,"java.io.OutputStream"
            ,"java.io.Reader"
            ,"java.io.StringReader"
            ,"java.io.StringWriter"
            ,"java.io.Writer"
            ,"java.lang.Void"
            ,"java.math.MathContext"
            ,"java.net.Inet4Address"
            ,"java.net.Inet6Address"
            ,"java.net.InetAddress"
            ,"java.net.InetSocketAddress"
            ,"java.net.SocketAddress"
            ,"java.nio.Buffer"
            ,"java.nio.ByteBuffer"
            ,"java.nio.CharBuffer"
            ,"java.nio.DoubleBuffer"
            ,"java.nio.FloatBuffer"
            ,"java.nio.IntBuffer"
            ,"java.nio.LongBuffer"
            ,"java.nio.ShortBuffer"
            ,"java.nio.charset.Charset"
            ,"java.text.DateFormat"
            ,"java.text.DecimalFormat"
            ,"java.text.Format"
            ,"java.text.NumberFormat"
            ,"java.text.SimpleDateFormat"
            ,"java.time.Clock"
            ,"java.time.format.DateTimeFormatter"
            ,"java.util.Currency"
            ,"java.util.Optional"
            ,"java.util.OptionalDouble"
            ,"java.util.OptionalInt"
            ,"java.util.OptionalLong"
            ,"java.util.regex.Pattern"

            ,"javax.management.AttributeList"

            ,"javax.management.relation.RoleList"
            ,"javax.management.relation.RoleUnresolvedList"

            ,"javax.print.attribute.standard.JobStateReason"
            ,"javax.print.attribute.standard.JobStateReasons"

            ,"javax.xml.datatype.XMLGregorianCalendar"

            ,"sun.security.krb5.Credentials"
            ,"sun.security.krb5.EncryptionKey"
            ,"sun.security.krb5.internal.KerberosTime"
            ,"sun.security.krb5.PrincipalName"
    };
    // @formatter:on

  private Set<Class<?>> expectedDefaultTypes;
  private RandomGeneratorService randomGeneratorService;

  @Before
  public void setup() {
    expectedDefaultTypes = new HashSet<Class<?>>();

    // Add the primitives
    expectedDefaultTypes.add(boolean.class);
    expectedDefaultTypes.add(byte.class);
    expectedDefaultTypes.add(char.class);
    expectedDefaultTypes.add(double.class);
    expectedDefaultTypes.add(float.class);
    expectedDefaultTypes.add(int.class);
    expectedDefaultTypes.add(long.class);
    expectedDefaultTypes.add(short.class);
    expectedDefaultTypes.add(void.class);

    for (final String type : expectedDefaultTypeNames) {
      try {
        expectedDefaultTypes.add(Class.forName(type));
      } catch (final ClassNotFoundException e) {
        LoggerFactory.getLogger(this.getClass()).warn("Failed for: [{0}]", e.getMessage(), e);
      }
    }

    ServiceRegistrar.getInstance().initializeRandomGeneratorService();
    randomGeneratorService = ServiceRegistrar.getInstance().getRandomGeneratorService();
  }

  @Test
  public void defaultRandomGeneratorServicePrePopulated() {
    reportDifferences();
    // Each runtime tier registers the types it has: Class.forName above drops the ones this JDK lacks.
    Affirm.affirmEquals("Types added / removed?", expectedDefaultTypes,
        new HashSet<Class<?>>(randomGeneratorService.getRegisteredTypes()));
  }

  private void reportDifferences() {
    Logger logger = LoggerFactory.getLogger(this.getClass());
    logger.info("Found that many types: [{0}]", expectedDefaultTypes.size());
    logger.info("List of Entries in the expected List but not in the registered list:");
    for (Class<?> expectedEntry : expectedDefaultTypes) {
      if (!randomGeneratorService.getRegisteredTypes().contains(expectedEntry))
        logger.error("\"" + expectedEntry.getName() + "\"");
    }
    logger.info("List of Registered types but not in the expected list:");
    for (Class<?> foundEntry : randomGeneratorService.getRegisteredTypes()) {
      if (!expectedDefaultTypes.contains(foundEntry))
        logger.error("\"" + foundEntry.getName() + "\"");
    }
  }

  @Test
  public void registersAGeneratorOnlyWhenItsTypeIsPresent() {
    final RandomGeneratorService service = new DefaultRandomGeneratorService();
    final boolean[] supplied = { false };
    Supplier<RandomGenerator> generator = new Supplier<RandomGenerator>() {
      public RandomGenerator get() {
        supplied[0] = true;
        return UUIDRandomGenerator.getInstance();
      }
    };

    Affirm.affirmFalse("Missing type registered", ServiceRegistrar.registerWhenPresent(service, "not.a.module.Type", generator));
    Affirm.affirmFalse("Supplier called for a missing type", supplied[0]);

    Affirm.affirmTrue("Present type not registered", ServiceRegistrar.registerWhenPresent(service, "java.util.UUID", generator));
    Affirm.affirmTrue("UUID not registered", service.getRegisteredTypes().contains(UUID.class));
  }

  @Test
  public void findsAPlatformModuleTypeWithoutAContextClassLoader() {
    final RandomGeneratorService service = new DefaultRandomGeneratorService();
    final Thread thread = Thread.currentThread();
    final ClassLoader contextClassLoader = thread.getContextClassLoader();
    thread.setContextClassLoader(null);
    try {
      Affirm.affirmTrue("java.sql.Timestamp should be found", ServiceRegistrar.registerWhenPresent(service,
          "java.sql.Timestamp", new Supplier<RandomGenerator>() {
            public RandomGenerator get() {
              return UUIDRandomGenerator.getInstance();
            }
          }));
    } finally {
      thread.setContextClassLoader(contextClassLoader);
    }
  }

  @Test
  public void RandomGeneratedValue() {
    final RandomGenerator defaultRandomGenerator = randomGeneratorService.getDefaultRandomGenerator();
    for (final Class<?> type : expectedDefaultTypes) {
      Affirm.affirmFalse(String.format("Error default random generator returned when expected a registered " + "type " +
          "[%s]", type), defaultRandomGenerator.equals(randomGeneratorService.getRandomGeneratorByType(type)));
    }
  }
}
