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

package com.openpojo.registry;

import java.util.function.Supplier;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.awt.BufferedImageRandomGenerator;
import com.openpojo.random.collection.AbstractCollectionRandomGenerator;
import com.openpojo.random.collection.CollectionRandomGenerator;
import com.openpojo.random.collection.list.*;
import com.openpojo.random.collection.queue.*;
import com.openpojo.random.collection.set.*;
import com.openpojo.random.generator.security.CredentialsRandomGenerator;
import com.openpojo.random.generator.security.EncryptionKeyRandomGenerator;
import com.openpojo.random.generator.security.KerberosTimeRandomGenerator;
import com.openpojo.random.generator.security.PrincipalNameRandomGenerator;
import com.openpojo.random.generator.time.InstantRandomGenerator;
import com.openpojo.random.generator.time.TimeZoneRandomGenerator;
import com.openpojo.random.generator.time.XMLGregorianCalendarRandomGenerator;
import com.openpojo.random.generator.time.ZoneIdRandomGenerator;
import com.openpojo.random.generator.time.ZonedDateTimeRandomGenerator;
import com.openpojo.random.impl.*;
import com.openpojo.random.internal.generator.jdk.BufferRandomGenerator;
import com.openpojo.random.internal.generator.jdk.CharsetRandomGenerator;
import com.openpojo.random.internal.generator.jdk.ClockRandomGenerator;
import com.openpojo.random.internal.generator.jdk.CurrencyRandomGenerator;
import com.openpojo.random.internal.generator.jdk.FileRandomGenerator;
import com.openpojo.random.internal.generator.jdk.FormatRandomGenerator;
import com.openpojo.random.internal.generator.jdk.InetAddressRandomGenerator;
import com.openpojo.random.internal.generator.jdk.MathContextRandomGenerator;
import com.openpojo.random.internal.generator.jdk.OptionalRandomGenerator;
import com.openpojo.random.internal.generator.jdk.PatternRandomGenerator;
import com.openpojo.random.internal.generator.jdk.StreamRandomGenerator;
import com.openpojo.random.internal.generator.print.JobStateReasonRandomGenerator;
import com.openpojo.random.internal.generator.time.JavaTimeRandomGenerator;
import com.openpojo.random.internal.service.DefaultRandomGeneratorService;
import com.openpojo.random.map.*;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.reflection.coverage.service.PojoCoverageFilterService;
import com.openpojo.reflection.coverage.service.PojoCoverageFilterServiceFactory;
import com.openpojo.reflection.internal.cache.PojoCache;
import com.openpojo.reflection.internal.service.DefaultPojoClassLookupService;
import com.openpojo.reflection.java.load.ClassUtil;
import com.openpojo.reflection.service.PojoClassLookupService;

/**
 * @author oshoukry
 * @deprecated Give a validator its generators with {@code ValidatorBuilder.withRandomGenerator(..)}, or register one
 *     for the JVM with {@code RandomFactory.addRandomGenerator(..)}, and get a {@code PojoClass} from
 *     {@code PojoClassFactory}. The coverage filter has no replacement yet: a register for coverage tools is planned
 *     for 1.x. Removed in 2.0.
 */
@Deprecated
public class ServiceRegistrar {
  private PojoCoverageFilterService pojoCoverageFilterService;
  private RandomGeneratorService randomGeneratorService;
  private PojoClassLookupService pojoClassLookupService;

  private ServiceRegistrar() {
    initializePojoCoverageFilterService();
    initializePojoClassLookupService();
    initializeRandomGeneratorService();
  }

  private void initializePojoCoverageFilterService() {
    setPojoCoverageFilterService(PojoCoverageFilterServiceFactory.configureAndGetPojoCoverageFilterService());
  }

  /**
   * Registers a generator only when the JDK has the module its type lives in. A jlink image can leave out java.sql,
   * java.xml, java.desktop or java.management, and touching a generator for a missing type fails with
   * NoClassDefFoundError. The probe uses OpenPojo's own class loader, which sees the platform modules even when the
   * thread has no context class loader, and does not initialize the type.
   *
   * @param service   the service to register with.
   * @param typeName  a class in the module the generator needs.
   * @param generator supplies the generator; only called when the type is present.
   * @return true if the generator was registered.
   */
  static boolean registerWhenPresent(RandomGeneratorService service, String typeName, Supplier<RandomGenerator> generator) {
    if (ClassUtil.loadClass(typeName, false, ServiceRegistrar.class.getClassLoader()) == null)
      return false;
    service.registerRandomGenerator(generator.get());
    return true;
  }

  public void initializeRandomGeneratorService() {

    final RandomGeneratorService newRandomGeneratorService = new DefaultRandomGeneratorService();

    // TODO: This code needs to move out of the registrar.
    // Default Generator
    newRandomGeneratorService.setDefaultRandomGenerator(new DefaultRandomGenerator());

    // register basic types.
    newRandomGeneratorService.registerRandomGenerator(VoidRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ObjectRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ClassRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(BasicRandomGenerator.getInstance());
    registerWhenPresent(newRandomGeneratorService, "java.sql.Timestamp",
        () -> TimestampRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(EnumRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(UUIDRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(URLRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(URIRandomGenerator.getInstance());

    // java.desktop
    registerWhenPresent(newRandomGeneratorService, "java.awt.image.BufferedImage",
        () -> BufferedImageRandomGenerator.getInstance());
    registerWhenPresent(newRandomGeneratorService, "javax.print.attribute.standard.JobStateReason",
        () -> JobStateReasonRandomGenerator.getInstance());
    registerWhenPresent(newRandomGeneratorService, "javax.print.attribute.standard.JobStateReasons",
        () -> JobStateReasonsRandomGenerator.getInstance());

    // Time
    newRandomGeneratorService.registerRandomGenerator(ZonedDateTimeRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ZoneIdRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(InstantRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(JavaTimeRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(TimeZoneRandomGenerator.getInstance());
    registerWhenPresent(newRandomGeneratorService, "javax.xml.datatype.XMLGregorianCalendar",
        () -> XMLGregorianCalendarRandomGenerator.getInstance());

    // JDK value types with no public constructor, and abstract ones
    newRandomGeneratorService.registerRandomGenerator(OptionalRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(CurrencyRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(PatternRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(InetAddressRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(BufferRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(CharsetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ClockRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(StreamRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(FormatRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(MathContextRandomGenerator.getInstance());

    // A JDK type whose constructors want input of a particular form (#232)
    newRandomGeneratorService.registerRandomGenerator(FileRandomGenerator.getInstance());

    // Security
    newRandomGeneratorService.registerRandomGenerator(CredentialsRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(PrincipalNameRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(EncryptionKeyRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(KerberosTimeRandomGenerator.getInstance());

    // Collection
    newRandomGeneratorService.registerRandomGenerator(AbstractCollectionRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(CollectionRandomGenerator.getInstance());

    // Lists
    newRandomGeneratorService.registerRandomGenerator(AbstractListRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(AbstractSequentialListRandomGenerator.getInstance());
    registerWhenPresent(newRandomGeneratorService, "javax.management.AttributeList",
        () -> AttributeListRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ArrayListRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(CopyOnWriteArrayListRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(LinkedListRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ListRandomGenerator.getInstance());
    registerWhenPresent(newRandomGeneratorService, "javax.management.relation.RoleList",
        () -> RoleListRandomGenerator.getInstance());
    registerWhenPresent(newRandomGeneratorService, "javax.management.relation.RoleUnresolvedList",
        () -> RoleUnresolvedListRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(StackRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(VectorRandomGenerator.getInstance());

    // Sets
    newRandomGeneratorService.registerRandomGenerator(AbstractSetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ConcurrentSkipListSetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(CopyOnWriteArraySetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(EnumSetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(HashSetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(LinkedHashSetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(NavigableSetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(SetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(SortedSetRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(TreeSetRandomGenerator.getInstance());

    // Queue
    newRandomGeneratorService.registerRandomGenerator(AbstractQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ArrayBlockingQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ArrayDequeRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(BlockingDequeRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(BlockingQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ConcurrentLinkedDequeRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ConcurrentLinkedQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(DelayQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(DequeRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(LinkedBlockingDequeRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(LinkedBlockingQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(LinkedTransferQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(PriorityBlockingQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(PriorityQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(QueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(SynchronousQueueRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(TransferQueueRandomGenerator.getInstance());

    // Map
    newRandomGeneratorService.registerRandomGenerator(AbstractMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ConcurrentHashMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(ConcurrentMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(EnumMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(HashMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(HashtableRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(IdentityHashMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(LinkedHashMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(MapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(NavigableMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(SortedMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(TreeMapRandomGenerator.getInstance());
    newRandomGeneratorService.registerRandomGenerator(WeakHashMapRandomGenerator.getInstance());
    setRandomGeneratorService(newRandomGeneratorService);
  }

  public void initializePojoClassLookupService() {
    pojoClassLookupService = new DefaultPojoClassLookupService();
  }

  public static ServiceRegistrar getInstance() {
    return Instance.INSTANCE;
  }

  public void setRandomGeneratorService(final RandomGeneratorService randomGeneratorService) {
    this.randomGeneratorService = randomGeneratorService;
  }

  public RandomGeneratorService getRandomGeneratorService() {
    return randomGeneratorService;
  }

  public PojoClassLookupService getPojoClassLookupService() {
    return pojoClassLookupService;
  }

  public PojoCoverageFilterService getPojoCoverageFilterService() {
    return pojoCoverageFilterService;
  }

  /**
   * Replace the coverage filter service; the PojoClasses cached so far were adapted by the old one, so they are
   * dropped from the cache.
   *
   * @param pojoCoverageFilterService
   *     The service that adapts every PojoClass built from now on.
   */
  public void setPojoCoverageFilterService(PojoCoverageFilterService pojoCoverageFilterService) {
    this.pojoCoverageFilterService = pojoCoverageFilterService;
    PojoCache.clear();
  }

  @Override
  public String toString() {
    return BusinessIdentity.toString(this);
  }

  private static class Instance {
    private static final ServiceRegistrar INSTANCE = new ServiceRegistrar();
  }

}
