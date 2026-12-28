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

package com.openpojo.validation.configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.utils.AttributeHelper;
import com.openpojo.registry.ServiceRegistrar;
import com.openpojo.registry.internal.ScopedConfiguration;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.configuration.sample.AConstantGetter;
import com.openpojo.validation.configuration.sample.AListOfNames;
import com.openpojo.validation.configuration.sample.AMapOfScores;
import com.openpojo.validation.configuration.sample.ATwicePrefixedField;
import com.openpojo.validation.configuration.sample.prefixed.APrefixedField;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

public class ValidatorConfigurationTest {
  private static final String CONSTANT = "constant";
  private static final int THREADS = 8;
  private static final int DRAWS_PER_THREAD = 10000;

  @Before
  public void noFieldPrefixIsRegisteredForTheJvm() {
    AttributeHelper.clearRegistry();
  }

  @After
  public void leaveNoFieldPrefixRegisteredForTheJvm() {
    AttributeHelper.clearRegistry();
  }

  @Test
  public void aValidatorsPrefixIsTriedBeforeThePrefixesRegisteredForTheJvm() {
    AttributeHelper.registerFieldPrefix("m");

    ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .withFieldPrefix("mm")
        .build()
        .validate(PojoClassFactory.getPojoClass(ATwicePrefixedField.class));
  }

  @Test
  public void aValidatorWithAFieldPrefixFindsTheAccessorsOfPrefixedFields() {
    prefixedValidator().validate(PojoClassFactory.getPojoClass(APrefixedField.class));
  }

  @Test
  public void validatorsWithAndWithoutAPrefixDoNotAffectEachOtherInEitherOrder() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(APrefixedField.class);

    assertFails(plainValidator(), pojoClass);
    prefixedValidator().validate(pojoClass);
    assertFails(plainValidator(), pojoClass);
    prefixedValidator().validate(pojoClass);

    Assert.assertFalse(PojoClassFactory.getPojoClass(APrefixedField.class).getPojoFields().get(0).hasGetter());
  }

  @Test
  public void aPackageIsValidatedWithTheValidatorsPrefix() {
    String packageName = APrefixedField.class.getPackage().getName();

    List<PojoClass> validated = prefixedValidator().validate(packageName);

    Assert.assertEquals(1, validated.size());
    try {
      plainValidator().validate(packageName);
      Assert.fail("Without the prefix the getter should be missing");
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("is missing a getter"));
    }
  }

  @Test
  public void aPackageIsValidatedRecursivelyWithTheValidatorsPrefix() {
    String packageName = APrefixedField.class.getPackage().getName();

    List<PojoClass> validated = prefixedValidator().validateRecursively(packageName);

    Assert.assertEquals(1, validated.size());
    try {
      plainValidator().validateRecursively(packageName);
      Assert.fail("Without the prefix the getter should be missing");
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("is missing a getter"));
    }
  }

  @Test
  public void aValidatorsPrefixDoesNotReachAnotherThread() throws Exception {
    final CountDownLatch prefixedRunStarted = new CountDownLatch(1);
    final CountDownLatch plainRunDone = new CountDownLatch(1);
    final AtomicReference<Throwable> prefixedRunFailure = new AtomicReference<Throwable>();
    final Validator prefixedAndWaiting = ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            prefixedRunStarted.countDown();
            try {
              plainRunDone.await(30, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
            }
          }
        })
        .withFieldPrefix("m")
        .build();
    Thread prefixedRun = new Thread(new Runnable() {
      public void run() {
        try {
          prefixedAndWaiting.validate(PojoClassFactory.getPojoClass(APrefixedField.class));
        } catch (Throwable failure) {
          prefixedRunFailure.set(failure);
        }
      }
    });

    prefixedRun.start();
    try {
      Assert.assertTrue(prefixedRunStarted.await(30, TimeUnit.SECONDS));
      assertFails(plainValidator(), PojoClassFactory.getPojoClass(APrefixedField.class));
    } finally {
      plainRunDone.countDown();
      prefixedRun.join(30000);
    }

    Assert.assertNull(prefixedRunFailure.get());
  }

  @Test
  public void aValidatorsGeneratorIsUsedOnlyByIt() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(AConstantGetter.class);
    Validator withGenerator = ValidatorBuilder.create().with(new GetterTester()).withRandomGenerator(constantStrings())
        .build();
    Validator plain = ValidatorBuilder.create().with(new GetterTester()).build();

    assertFails(plain, pojoClass);
    withGenerator.validate(pojoClass);
    assertFails(plain, pojoClass);

    Assert.assertNotEquals(CONSTANT, RandomFactory.getRandomValue(String.class));
  }

  @Test
  public void aValidatorsGeneratorAlsoFillsValuesBuiltFromOthers() {
    final List<String> drawn = new ArrayList<String>();
    ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            drawn.addAll(Arrays.asList(RandomFactory.getRandomValue(String[].class)));
          }
        })
        .withRandomGenerator(constantStrings())
        .build()
        .validate(PojoClassFactory.getPojoClass(AConstantGetter.class));

    Assert.assertFalse(drawn.isEmpty());
    for (String value : drawn)
      Assert.assertEquals(CONSTANT, value);
  }

  @Test
  public void aValidatorsGeneratorForASubtypeGivesWayToAnExactDefaultForAParameterizedField() {
    final List<Object> drawn = new ArrayList<Object>();
    ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            for (PojoField field : pojoClass.getPojoFields())
              drawn.add(RandomFactory.getRandomValue(field));
          }
        })
        .withRandomGenerator(linkedLists(LinkedList.class))
        .build()
        .validate(PojoClassFactory.getPojoClass(AListOfNames.class));

    Assert.assertEquals(2, drawn.size());
    for (Object list : drawn)
      Assert.assertEquals(ArrayList.class, list.getClass());
  }

  @Test
  public void aValidatorsGeneratorForTheExactTypeIsUsedForAParameterizedField() {
    final List<Object> drawn = new ArrayList<Object>();
    ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            for (PojoField field : pojoClass.getPojoFields())
              drawn.add(RandomFactory.getRandomValue(field));
          }
        })
        .withRandomGenerator(linkedLists(List.class))
        .build()
        .validate(PojoClassFactory.getPojoClass(AListOfNames.class));

    Assert.assertEquals(2, drawn.size());
    for (Object list : drawn)
      Assert.assertEquals(LinkedList.class, list.getClass());
  }

  @Test
  public void aPlainGeneratorIsUsedForAParameterizedField() {
    final List<Object> drawn = new ArrayList<Object>();
    ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            for (PojoField field : pojoClass.getPojoFields())
              drawn.add(RandomFactory.getRandomValue(field));
          }
        })
        .withRandomGenerator(plainLinkedLists())
        .build()
        .validate(PojoClassFactory.getPojoClass(AListOfNames.class));

    Assert.assertEquals(LinkedList.class, drawn.get(0).getClass());
    Assert.assertEquals(LinkedList.class, drawn.get(1).getClass());
  }

  @Test(expected = UnsupportedOperationException.class)
  public void aValidatorsGeneratorsCannotBeAddedToOnceBuilt() {
    new ScopedConfiguration(Collections.singletonList(constantStrings()), Collections.<String>emptyList(), 0L)
        .getRandomGeneratorService().registerRandomGenerator(constantStrings());
  }

  @Test(expected = UnsupportedOperationException.class)
  public void aValidatorsDefaultGeneratorCannotBeReplacedOnceBuilt() {
    new ScopedConfiguration(Collections.singletonList(constantStrings()), Collections.<String>emptyList(), 0L)
        .getRandomGeneratorService().setDefaultRandomGenerator(constantStrings());
  }

  @Test
  public void aValidatorsGeneratorsAreListedBeforeTheJvmsAndTheDefaultIsTheJvms() {
    RandomGeneratorService generators = new ScopedConfiguration(
        Collections.singletonList(linkedLists(LinkedList.class)), Collections.<String>emptyList(), 0L)
        .getRandomGeneratorService();
    RandomGeneratorService jvmGenerators = ServiceRegistrar.getInstance().getRandomGeneratorService();

    List<Class<?>> registered = new ArrayList<Class<?>>(generators.getRegisteredTypes());

    Assert.assertEquals(LinkedList.class, registered.get(0));
    Assert.assertTrue(registered.containsAll(jvmGenerators.getRegisteredTypes()));
    Assert.assertSame(jvmGenerators.getDefaultRandomGenerator(), generators.getDefaultRandomGenerator());
  }

  @Test
  public void validatorsWithTheSamePrefixesShareTheirPojoClasses() {
    PojoClass first = pojoClassBuiltBy(ValidatorBuilder.create().withFieldPrefix("m"));
    PojoClass second = pojoClassBuiltBy(ValidatorBuilder.create().withFieldPrefix("m"));
    PojoClass other = pojoClassBuiltBy(ValidatorBuilder.create().withFieldPrefix("m").withFieldPrefix("x"));

    Assert.assertSame(first, second);
    Assert.assertNotSame(first, other);
    Assert.assertTrue(first.getPojoFields().get(0).hasGetter());
  }

  @Test
  public void aValidatorRunInsideAnotherUsesTheSeedOfTheOneRunning() {
    final SeedRecorder inside = new SeedRecorder();
    final SeedRecorder after = new SeedRecorder();
    final Validator inner = ValidatorBuilder.create().with(inside).withSeed(2).build();

    ValidatorBuilder.create()
        .with(testerRunning(inner, PojoClassFactory.getPojoClass(AConstantGetter.class)), after)
        .withSeed(1)
        .build()
        .validate(PojoClassFactory.getPojoClass(AConstantGetter.class));

    Assert.assertEquals(1L, inside.seed);
    Assert.assertEquals(1L, after.seed);
    Assert.assertNull(ScopedConfiguration.current());
  }

  @Test
  public void aValidatorRunInsideAnotherUsesTheGeneratorsOfTheOneRunningAndNotItsOwn() {
    Assert.assertEquals(CONSTANT, stringDrawnInside(ValidatorBuilder.create().withRandomGenerator(constantStrings()),
        ValidatorBuilder.create()));
    Assert.assertNotEquals(CONSTANT, stringDrawnInside(ValidatorBuilder.create(),
        ValidatorBuilder.create().withRandomGenerator(constantStrings())));
  }

  @Test
  public void aValidatorRunFromARuleOfAnotherUsesThePrefixesOfTheOneRunning() {
    final PojoClass builtWithoutPrefixes = PojoClassFactory.getPojoClass(APrefixedField.class);
    assertFails(plainValidator(), builtWithoutPrefixes);

    ValidatorBuilder.create()
        .with(new Rule() {
          public void evaluate(PojoClass pojoClass) {
            plainValidator().validate(builtWithoutPrefixes);
          }
        })
        .withFieldPrefix("m")
        .build()
        .validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
  }

  @Test
  public void aFailureOfAValidatorRunInsideAnotherNamesTheSeedOfTheOneRunning() {
    Validator inner = ValidatorBuilder.create().with(new GetterTester()).withSeed(2).build();
    Validator outer = ValidatorBuilder.create()
        .with(testerRunning(inner, PojoClassFactory.getPojoClass(AConstantGetter.class)))
        .withSeed(1)
        .build();
    try {
      outer.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("(random values from ValidatorBuilder.withSeed(1L))"));
      Assert.assertFalse(failure.getMessage(), failure.getMessage().contains("withSeed(2L)"));
      Assert.assertEquals(0, failure.getSuppressed().length);
      return;
    }
    Assert.fail("The constant getter should have failed");
  }

  @Test
  public void aValidatorRunInsideAnotherLogsAWarningAndNoSeedOfItsOwn() {
    final Validator inner = ValidatorBuilder.create().with(new SeedRecorder()).withSeed(2).build();

    List<LogEvent> events = loggedByValidatorsWhile(new Runnable() {
      public void run() {
        ValidatorBuilder.create()
            .with(testerRunning(inner, PojoClassFactory.getPojoClass(AConstantGetter.class)))
            .withSeed(1)
            .build()
            .validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
      }
    });

    Assert.assertEquals(2, events.size());
    Assert.assertEquals(LogEvent.Priority.DEBUG, events.get(0).getPriority());
    Assert.assertEquals(LogEvent.Priority.WARN, events.get(1).getPriority());
    Assert.assertEquals("A validator was run while a validator was already running on this thread: it uses the seed "
        + "and configuration of the one already running. Run it on its own for it to use what it was built with.",
        events.get(1).getMessage());
  }

  @Test
  public void aValidatorLogsItsSeedAtDebugEachTimeItStarts() {
    final String packageName = AConstantGetter.class.getPackage().getName() + ".prefixed";
    final Validator validator = ValidatorBuilder.create().with(new SeedRecorder()).withSeed(4152776493L).build();

    List<LogEvent> events = loggedByValidatorsWhile(new Runnable() {
      public void run() {
        validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
        validator.validate(Collections.singletonList(PojoClassFactory.getPojoClass(AConstantGetter.class)));
        validator.validate(packageName);
        validator.validateRecursively(packageName);
      }
    });

    Assert.assertEquals(4, events.size());
    for (LogEvent event : events) {
      Assert.assertEquals(LogEvent.Priority.DEBUG, event.getPriority());
      Assert.assertEquals("Validating with random values from ValidatorBuilder.withSeed(4152776493L)",
          event.getMessage());
    }
  }

  @Test
  public void validatorsBuiltByOneBuilderShareItsSeed() {
    SeedRecorder recorder = new SeedRecorder();
    ValidatorBuilder builder = ValidatorBuilder.create().with(recorder);
    builder.build().validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    long first = recorder.seed;

    builder.build().validate(PojoClassFactory.getPojoClass(AConstantGetter.class));

    Assert.assertEquals(first, recorder.seed);
  }

  @Test
  public void validatorsWithTheSameSeedDrawTheSameValues() {
    Assert.assertEquals(valuesDrawnWithSeed(42), valuesDrawnWithSeed(42));
    Assert.assertNotEquals(valuesDrawnWithSeed(42), valuesDrawnWithSeed(43));
  }

  @Test
  public void aValidatorBuiltWithoutASeedMakesOneOfItsOwn() {
    Assert.assertNotEquals(seedOf(ValidatorBuilder.create()), seedOf(ValidatorBuilder.create()));
    Assert.assertNotEquals(seedOf(ValidatorBuilder.create()), RandomSource.getSeed());
  }

  @Test
  public void aValidatorKeepsItsSeedFromRunToRun() {
    SeedRecorder recorder = new SeedRecorder();
    Validator validator = ValidatorBuilder.create().with(recorder).build();
    validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    long first = recorder.seed;

    validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));

    Assert.assertEquals(first, recorder.seed);
  }

  @Test
  public void theSeedAValidatorMadeRepeatsItsValuesInAnother() {
    DrawingTester drawing = new DrawingTester();
    ValidatorBuilder.create().with(drawing).build().validate(PojoClassFactory.getPojoClass(AConstantGetter.class));

    Assert.assertEquals(drawing.drawn, valuesDrawnWithSeed(drawing.seed));
  }

  @Test
  public void aValidatorDrawsTheSameValuesOnAnyThread() throws InterruptedException {
    final DrawingTester drawing = new DrawingTester();
    final Validator validator = ValidatorBuilder.create().with(drawing).build();
    validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    List<Long> onThisThread = drawing.drawn;

    Thread other = new Thread(new Runnable() {
      public void run() {
        validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
      }
    }, "another thread");
    other.start();
    other.join();

    Assert.assertNotSame(onThisThread, drawing.drawn);
    Assert.assertEquals(onThisThread, drawing.drawn);
  }

  @Test
  public void aValidatorRunByThreadsAtTheSameTimeGivesEachTheSameValues() throws InterruptedException {
    final List<List<Long>> drawnByEachThread = Collections.synchronizedList(new ArrayList<List<Long>>());
    final Validator validator = ValidatorBuilder.create().with(new Tester() {
      public void run(PojoClass pojoClass) {
        List<Long> drawn = new ArrayList<Long>();
        for (int i = 0; i < DRAWS_PER_THREAD; i++)
          drawn.add(RandomSource.getRandom().nextLong());
        drawnByEachThread.add(drawn);
      }
    }).build();
    final CountDownLatch together = new CountDownLatch(1);
    List<Thread> threads = new ArrayList<Thread>();
    for (int i = 0; i < THREADS; i++) {
      Thread thread = new Thread(new Runnable() {
        public void run() {
          try {
            together.await();
          } catch (InterruptedException interrupted) {
            throw new IllegalStateException(interrupted);
          }
          validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
        }
      });
      threads.add(thread);
      thread.start();
    }

    together.countDown();
    for (Thread thread : threads)
      thread.join();

    Assert.assertEquals(THREADS, drawnByEachThread.size());
    for (List<Long> drawn : drawnByEachThread)
      Assert.assertEquals(drawnByEachThread.get(0), drawn);
  }

  @Test
  public void aThreadStartedWhileAValidatorRunsDoesNotDrawFromItsSeed() throws InterruptedException {
    final long[] seedOfTheStartedThread = new long[1];
    ValidatorBuilder.create().with(new Tester() {
      public void run(PojoClass pojoClass) {
        Thread started = new Thread(new Runnable() {
          public void run() {
            seedOfTheStartedThread[0] = RandomSource.getSeed();
          }
        });
        started.start();
        try {
          started.join();
        } catch (InterruptedException interrupted) {
          throw new IllegalStateException(interrupted);
        }
      }
    }).withSeed(42).build().validate(PojoClassFactory.getPojoClass(AConstantGetter.class));

    Assert.assertNotEquals(42L, seedOfTheStartedThread[0]);
  }

  @Test
  public void aFailureOfAValidatorBuiltWithoutASeedNamesTheOneItMade() {
    SeedRecorder recorder = new SeedRecorder();
    Validator validator = ValidatorBuilder.create().with(recorder, new GetterTester()).build();
    try {
      validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(),
          containsString("(random values from ValidatorBuilder.withSeed(" + recorder.seed + "L))"));
      return;
    }
    Assert.fail("The constant getter should have failed");
  }

  @Test
  public void aValidatorsSeedLeavesTheThreadsSeedAlone() {
    long threadSeed = RandomSource.getSeed();

    valuesDrawnWithSeed(threadSeed + 1);

    Assert.assertEquals(threadSeed, RandomSource.getSeed());
  }

  @Test
  public void aValidatorsSeedLeavesTheThreadsRandomValuesAlone() {
    RandomSource.reseed("before");
    long expected = RandomSource.getRandom().nextLong();
    RandomSource.reseed("before");

    valuesDrawnWithSeed(42);

    Assert.assertEquals(expected, RandomSource.getRandom().nextLong());
  }

  @Test
  public void aFailureNamesTheValidatorsSeed() {
    Validator validator = ValidatorBuilder.create().with(new GetterTester()).withSeed(42).build();
    try {
      validator.validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
      Assert.fail("The constant getter should have failed");
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("(random values from ValidatorBuilder.withSeed(42L))"));
    }
  }

  @Test
  public void theDefaultsComeBackAfterAFailingRun() {
    Validator failing = ValidatorBuilder.create()
        .with(new Rule() {
          public void evaluate(PojoClass pojoClass) {
            Affirm.fail("this rule always fails");
          }
        })
        .withFieldPrefix("m")
        .withRandomGenerator(constantStrings())
        .withSeed(42)
        .build();

    assertFails(failing, PojoClassFactory.getPojoClass(APrefixedField.class));

    Assert.assertFalse(PojoClassFactory.getPojoClass(APrefixedField.class).getPojoFields().get(0).hasGetter());
    Assert.assertNotEquals(CONSTANT, RandomFactory.getRandomValue(String.class));
    Assert.assertNotEquals(42L, RandomSource.getSeed());
  }

  private static Validator prefixedValidator() {
    return ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .withFieldPrefix("m")
        .build();
  }

  private static Validator plainValidator() {
    return ValidatorBuilder.create().with(new GetterMustExistRule()).build();
  }

  private static Tester testerRunning(final Validator validator, final PojoClass onThis) {
    return new Tester() {
      public void run(PojoClass pojoClass) {
        validator.validate(onThis);
      }
    };
  }

  private static String stringDrawnInside(ValidatorBuilder outer, ValidatorBuilder inner) {
    final List<String> strings = new ArrayList<String>();
    Validator drawing = inner.with(new Tester() {
      public void run(PojoClass pojoClass) {
        strings.add(RandomFactory.getRandomValue(String.class));
      }
    }).build();
    outer.with(testerRunning(drawing, PojoClassFactory.getPojoClass(AConstantGetter.class))).build()
        .validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    return strings.get(0);
  }

  private static List<LogEvent> loggedByValidatorsWhile(Runnable running) {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(Validator.class);
    try {
      running.run();
      return spyAppender.getEventsForLogger(Validator.class);
    } finally {
      spyAppender.stopCaptureForLogger(Validator.class);
      LoggerFactory.autoDetect();
    }
  }

  private static long seedOf(ValidatorBuilder builder) {
    SeedRecorder recorder = new SeedRecorder();
    builder.with(recorder).build().validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    return recorder.seed;
  }

  private static class SeedRecorder implements Tester {
    private long seed;

    public void run(PojoClass pojoClass) {
      seed = RandomSource.getSeed();
    }
  }

  private static class DrawingTester implements Tester {
    private List<Long> drawn;
    private long seed;

    public void run(PojoClass pojoClass) {
      seed = RandomSource.getSeed();
      drawn = new ArrayList<Long>();
      for (int i = 0; i < 5; i++)
        drawn.add(RandomFactory.getRandomValue(Long.class));
    }
  }

  private static List<Long> valuesDrawnWithSeed(long seed) {
    final List<Long> drawn = new ArrayList<Long>();
    ValidatorBuilder.create()
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            for (int i = 0; i < 5; i++)
              drawn.add(RandomFactory.getRandomValue(Long.class));
          }
        })
        .withSeed(seed)
        .build()
        .validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    return drawn;
  }

  private static void assertFails(Validator validator, PojoClass pojoClass) {
    try {
      validator.validate(pojoClass);
    } catch (AssertionError expected) {
      return;
    }
    Assert.fail("Validation should have failed");
  }

  private static RandomGenerator linkedLists(final Class<?> type) {
    return new ParameterizableRandomGenerator() {
      public Collection<Class<?>> getTypes() {
        return Collections.<Class<?>>singletonList(type);
      }

      public Object doGenerate(Class<?> type) {
        return new LinkedList<Object>();
      }

      public Object doGenerate(Parameterizable parameterizedType) {
        return new LinkedList<Object>();
      }
    };
  }

  private static PojoClass pojoClassBuiltBy(ValidatorBuilder builder) {
    final List<PojoClass> built = new ArrayList<PojoClass>();
    builder.with(new Tester() {
      public void run(PojoClass pojoClass) {
        built.add(PojoClassFactory.getPojoClass(APrefixedField.class));
      }
    }).build().validate(PojoClassFactory.getPojoClass(AConstantGetter.class));
    return built.get(0);
  }

  @Test
public void aPlainMapGeneratorIsUsedForAParameterizedField() {
  final List<Object> drawn = new ArrayList<Object>();
  ValidatorBuilder.create()
      .withRandomGenerator(plainTreeMaps())
      .with(new Tester() {
        public void run(PojoClass pojoClass) {
          AMapOfScores instance = RandomFactory.getRandomValue(AMapOfScores.class);
          drawn.add(instance.scores);
          drawn.add(instance.everything);
        }
      })
      .build()
      .validate(PojoClassFactory.getPojoClass(AMapOfScores.class));
  Assert.assertTrue(drawn.get(0) instanceof TreeMap);
  Assert.assertTrue(drawn.get(1) instanceof TreeMap);
}

private static RandomGenerator plainLinkedLists() {
    return new RandomGenerator() {
      public Collection<Class<?>> getTypes() {
        return Collections.<Class<?>>singletonList(List.class);
      }

      public Object doGenerate(Class<?> type) {
        return new LinkedList<Object>();
      }
    };
  }

  private static RandomGenerator plainTreeMaps() {
  return new RandomGenerator() {
    public Collection<Class<?>> getTypes() {
      return Collections.<Class<?>>singletonList(Map.class);
    }
    public Object doGenerate(Class<?> type) {
      return new TreeMap<Object, Object>();
    }
  };
}

private static RandomGenerator constantStrings() {
    return new RandomGenerator() {
      public Collection<Class<?>> getTypes() {
        return Collections.<Class<?>>singletonList(String.class);
      }

      public Object doGenerate(Class<?> type) {
        return CONSTANT;
      }
    };
  }
}
