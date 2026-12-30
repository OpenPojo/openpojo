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

package com.openpojo.validation.test.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.ValidatorBuilder;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

/**
 * GetterTester reads the getter of a final field on the least complete instance and on the most complete one, and
 * never fails a class because its longer constructor does not take random values: it then tests with the one.
 */
public class GetterTesterCheckingConstructorTest {
  private static final int SEEDS = 64;
  private static final String GETTER_FAILURE = "Getter returned non equal value for field=";
  private static final String ON_THE_MOST_COMPLETE = "on the instance built through the constructor with the most"
      + " parameters";

  @Test
  public void aClassWhoseLongerConstructorChecksItsArgumentPassesOnEverySeed() {
    assertPassesOnEverySeed(APage.class);
  }

  @Test
  public void aClassWhoseLongerConstructorRunsOutOfMemoryPassesOnEverySeed() {
    assertPassesOnEverySeed(ARing.class);
  }

  @Test
  public void aGetterThatReturnsAConstantFailsOnEverySeed() {
    assertFailsOnEverySeedNaming("size", APageWhoseSizeIsAConstant.class);
  }

  @Test
  public void aGetterThatReturnsAnotherFieldFailsOnEverySeed() {
    assertFailsOnEverySeedNaming("title", APageWhoseTitleIsItsSubtitle.class);
  }

  @Test
  public void swappedGettersFailOnTheMostCompleteInstanceWhenTheShortestConstructorLeavesBothFieldsNull() {
    for (long seed = 0; seed < SEEDS; seed++) {
      final String failure = failureOf(SwappedGetters.class, seed);
      assertThat("seed " + seed, failure, containsString(GETTER_FAILURE));
      assertThat("seed " + seed, failure, containsString(ON_THE_MOST_COMPLETE));
    }
  }

  @Test
  public void aFailureOnTheLeastCompleteInstanceDoesNotNameTheMostComplete() {
    final String failure = failureOf(APageWhoseSizeIsAConstant.class, 1);

    assertThat(failure, containsString(GETTER_FAILURE));
    assertThat(failure, not(containsString(ON_THE_MOST_COMPLETE)));
  }

  @Test
  public void aConstructorThatRefusesRandomValuesIsAWarningAndTheGetterIsTestedWithTheOneValue() {
    final List<LogEvent> events = eventsWhileRunningOn(APercentage.class);

    final List<LogEvent> warnings = otherThan(LogEvent.Priority.DEBUG, events);
    assertThat(warnings.toString(), warnings.size(), is(1));
    assertThat(warnings.get(0).getPriority(), is(LogEvent.Priority.WARN));
    assertThat(warnings.get(0).getMessage(), containsString("The getters of the final fields of ["
        + APercentage.class.getName() + "] are tested with one value each"));
    assertThat(warnings.get(0).getMessage(), containsString("java.lang.IllegalArgumentException: not a percentage"));
    assertThat(events.toString(), readsOfAGetterIn(events), is(1));
  }

  @Test
  public void aConstructorThatRunsOutOfMemoryIsAWarning() {
    final List<LogEvent> warnings = otherThan(LogEvent.Priority.DEBUG, eventsWhileRunningOn(AlwaysOutOfMemory.class));

    assertThat(warnings.toString(), warnings.size(), is(1));
    assertThat(warnings.get(0).getPriority(), is(LogEvent.Priority.WARN));
    assertThat(warnings.get(0).getMessage(), containsString("java.lang.OutOfMemoryError: stand-in"));
  }

  @Test
  public void theWarningNamesWhyAnArgumentCouldNotBeMade() {
    final List<LogEvent> warnings = otherThan(LogEvent.Priority.DEBUG,
        eventsWhileRunningOn(AHolderOfAPartThatCannotBeMade.class));

    assertThat(warnings.toString(), warnings.size(), is(1));
    assertThat(warnings.get(0).getMessage(), containsString("Failed to create parameters to pass to constructor"));
    assertThat(warnings.get(0).getMessage(), containsString(", caused by java.lang.IllegalStateException: no part can"
        + " be made"));
  }

  @Test
  public void aConstructorThatTakesRandomValuesIsNoWarningAndEachGetterIsReadOnBothInstances() {
    final List<LogEvent> events = eventsWhileRunningOn(SwappedGettersCorrected.class);

    assertThat(otherThan(LogEvent.Priority.DEBUG, events), is(Collections.<LogEvent>emptyList()));
    assertThat(events.toString(), readsOfAGetterIn(events), is(4));
  }

  @Test
  public void aStaticFinalFieldIsReadOnceWhereverItIsDeclared() {
    assertThat(readsOfAGetterIn(eventsWhileRunningOn(AStaticFinalFieldAfterAFinalField.class)), is(3));
    assertThat(readsOfAGetterIn(eventsWhileRunningOn(AStaticFinalFieldBeforeAFinalField.class)), is(3));
  }

  @Test
  public void aWrongGetterIsCaughtOnTheLeastCompleteInstanceWhenTheLongerConstructorRefuses() {
    for (long seed = 0; seed < SEEDS; seed++)
      assertThat("seed " + seed, failureOf(APercentageWhoseGetterIsAConstant.class, seed),
          containsString(GETTER_FAILURE));
  }

  @Test
  public void theMostCompleteInstanceIsBuiltOnceForAllTheFinalFields() {
    CountsItsLongerConstructor.TwoFinalFields.calls = 0;

    new GetterTester().run(getPojoClass(CountsItsLongerConstructor.TwoFinalFields.class));

    assertThat(CountsItsLongerConstructor.TwoFinalFields.calls, is(1));
  }

  @Test
  public void aConstructorThatRefusesIsTriedOnceAndWarnedOfOnceForAllTheFinalFields() {
    CountsItsLongerConstructor.RefusingWithTwoFinalFields.calls = 0;

    final List<LogEvent> events = eventsWhileRunningOn(CountsItsLongerConstructor.RefusingWithTwoFinalFields.class);

    assertThat(CountsItsLongerConstructor.RefusingWithTwoFinalFields.calls, is(1));
    assertThat(events.toString(), otherThan(LogEvent.Priority.DEBUG, events).size(), is(1));
    assertThat(events.toString(), readsOfAGetterIn(events), is(2));
  }

  @Test
  public void aGetterThatThrowsOnTheMostCompleteInstanceSaysWhichInstanceItWas() {
    try {
      new GetterTester().run(getPojoClass(AGetterThatThrowsOnASetName.class));
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("threw java.lang.IllegalStateException: the name is set"));
      assertThat(expected.getMessage(), containsString(ON_THE_MOST_COMPLETE));
      return;
    }
    Assert.fail("GetterTester did not read getName() on the most complete instance");
  }

  @Test
  public void theMostCompleteInstanceIsNotBuiltForAClassWithoutAFinalFieldToTest() {
    CountsItsLongerConstructor.NoFinalField.calls = 0;
    CountsItsLongerConstructor.AFinalFieldWithoutAGetter.calls = 0;
    CountsItsLongerConstructor.OnlyAStaticFinalField.calls = 0;

    new GetterTester().run(getPojoClass(CountsItsLongerConstructor.NoFinalField.class));
    new GetterTester().run(getPojoClass(CountsItsLongerConstructor.AFinalFieldWithoutAGetter.class));
    new GetterTester().run(getPojoClass(CountsItsLongerConstructor.OnlyAStaticFinalField.class));

    assertThat(CountsItsLongerConstructor.NoFinalField.calls, is(0));
    assertThat(CountsItsLongerConstructor.AFinalFieldWithoutAGetter.calls, is(0));
    assertThat(CountsItsLongerConstructor.OnlyAStaticFinalField.calls, is(0));
  }

  @Test
  public void theMostCompleteInstanceIsNotBuiltWhenEveryFinalFieldIsSkippedByName() {
    CountsItsLongerConstructor.TwoFinalFields.calls = 0;

    new GetterTester("first", "second").run(getPojoClass(CountsItsLongerConstructor.TwoFinalFields.class));

    assertThat(CountsItsLongerConstructor.TwoFinalFields.calls, is(0));
  }

  private static void assertPassesOnEverySeed(final Class<?> type) {
    final List<String> failures = new ArrayList<String>();
    for (long seed = 0; seed < SEEDS; seed++) {
      try {
        validate(type, seed);
      } catch (Throwable failure) {
        failures.add("seed " + seed + ": " + failure);
      }
    }
    assertThat(type.getName() + " failed on some seeds", failures, is(Collections.<String>emptyList()));
  }

  private static void assertFailsOnEverySeedNaming(final String fieldName, final Class<?> type) {
    for (long seed = 0; seed < SEEDS; seed++) {
      final String failure = failureOf(type, seed);
      assertThat("seed " + seed, failure, containsString(GETTER_FAILURE));
      assertThat("seed " + seed, failure, containsString(type.getName() + "." + fieldName + ","));
    }
  }

  private static String failureOf(final Class<?> type, final long seed) {
    try {
      validate(type, seed);
    } catch (AssertionError failure) {
      return failure.getMessage();
    }
    throw new AssertionError(type.getName() + " passed GetterTester on seed " + seed);
  }

  private static void validate(final Class<?> type, final long seed) {
    ValidatorBuilder.create().with(new GetterTester()).withSeed(seed).build().validate(getPojoClass(type));
  }

  private static List<LogEvent> eventsWhileRunningOn(final Class<?> type) {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    final SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(GetterTester.class);
    try {
      new GetterTester().run(getPojoClass(type));
      return spyAppender.getEventsForLogger(GetterTester.class);
    } finally {
      spyAppender.stopCaptureForLogger(GetterTester.class);
      LoggerFactory.autoDetect();
    }
  }

  private static List<LogEvent> otherThan(final LogEvent.Priority priority, final List<LogEvent> events) {
    final List<LogEvent> others = new ArrayList<LogEvent>();
    for (final LogEvent event : events)
      if (event.getPriority() != priority)
        others.add(event);
    return others;
  }

  private static int readsOfAGetterIn(final List<LogEvent> events) {
    int reads = 0;
    for (final LogEvent event : events)
      if (event.getMessage().startsWith("Testing Field ["))
        reads++;
    return reads;
  }

  /** A correct class: the longer constructor refuses about half of all random sizes. */
  public static class APage {
    private final String title;
    private final int size;

    public APage(String title) {
      this(title, 10);
    }

    public APage(String title, int size) {
      if (size <= 0)
        throw new IllegalArgumentException("size must be positive");
      this.title = title;
      this.size = size;
    }

    public String getTitle() {
      return title;
    }

    public int getSize() {
      return size;
    }
  }

  /**
   * A correct class whose longer constructor allocates by its argument. The error is thrown by hand above a bound,
   * so the test neither depends on the heap nor allocates gigabytes.
   */
  public static class ARing {
    private final long[] slots;

    public ARing() {
      this(16);
    }

    public ARing(int capacity) {
      if (capacity > 1024)
        throw new OutOfMemoryError("stand-in for new long[" + capacity + "]");
      this.slots = new long[capacity];
    }

    public long[] getSlots() {
      return slots;
    }
  }

  public static class APageWhoseSizeIsAConstant {
    private final String title;
    private final int size;

    public APageWhoseSizeIsAConstant(String title) {
      this(title, 10);
    }

    public APageWhoseSizeIsAConstant(String title, int size) {
      if (size <= 0)
        throw new IllegalArgumentException("size must be positive");
      this.title = title;
      this.size = size;
    }

    public String getTitle() {
      return title;
    }

    public int getSize() {
      return 7;
    }
  }

  public static class APageWhoseTitleIsItsSubtitle {
    private final String title;
    private final String subtitle;
    private final int size;

    public APageWhoseTitleIsItsSubtitle(String title) {
      this(title, "none", 10);
    }

    public APageWhoseTitleIsItsSubtitle(String title, String subtitle, int size) {
      if (size <= 0)
        throw new IllegalArgumentException("size must be positive");
      this.title = title;
      this.subtitle = subtitle;
      this.size = size;
    }

    public String getTitle() {
      return subtitle;
    }

    public String getSubtitle() {
      return subtitle;
    }

    public int getSize() {
      return size;
    }
  }

  /** The least complete instance holds null in both fields, so only the most complete one tells the getters apart. */
  public static class SwappedGetters {
    private final String first;
    private final String second;

    public SwappedGetters() {
      this.first = null;
      this.second = null;
    }

    public SwappedGetters(String first, String second) {
      this.first = first;
      this.second = second;
    }

    public String getFirst() {
      return second;
    }

    public String getSecond() {
      return first;
    }
  }

  public static class SwappedGettersCorrected {
    private final String first;
    private final String second;

    public SwappedGettersCorrected() {
      this.first = null;
      this.second = null;
    }

    public SwappedGettersCorrected(String first, String second) {
      this.first = first;
      this.second = second;
    }

    public String getFirst() {
      return first;
    }

    public String getSecond() {
      return second;
    }
  }

  /** A correct class: no random int is a percentage, bar one in forty million. */
  public static class APercentage {
    private final int value;

    public APercentage() {
      this(50);
    }

    public APercentage(int value) {
      if (value < 0 || value > 100)
        throw new IllegalArgumentException("not a percentage: " + value);
      this.value = value;
    }

    public int getValue() {
      return value;
    }
  }

  public static class APercentageWhoseGetterIsAConstant {
    private final int value;

    public APercentageWhoseGetterIsAConstant() {
      this(50);
    }

    public APercentageWhoseGetterIsAConstant(int value) {
      if (value < 0 || value > 100)
        throw new IllegalArgumentException("not a percentage: " + value);
      this.value = value;
    }

    public int getValue() {
      return 7;
    }
  }

  public static class AHolderOfAPartThatCannotBeMade {
    private final APartThatCannotBeMade part;

    public AHolderOfAPartThatCannotBeMade() {
      this.part = null;
    }

    public AHolderOfAPartThatCannotBeMade(APartThatCannotBeMade part) {
      this.part = part;
    }

    public APartThatCannotBeMade getPart() {
      return part;
    }
  }

  public static class APartThatCannotBeMade {
    public APartThatCannotBeMade() {
      throw new IllegalStateException("no part can be made");
    }
  }

  public static class AlwaysOutOfMemory {
    private final long[] slots;

    public AlwaysOutOfMemory() {
      this.slots = new long[0];
    }

    public AlwaysOutOfMemory(int capacity) {
      throw new OutOfMemoryError("stand-in for new long[" + capacity + "]");
    }

    public long[] getSlots() {
      return slots;
    }
  }

  /** The least complete instance holds no name, so the getter throws on the most complete one alone. */
  public static class AGetterThatThrowsOnASetName {
    private final String name;

    public AGetterThatThrowsOnASetName() {
      this.name = null;
    }

    public AGetterThatThrowsOnASetName(String name) {
      this.name = name;
    }

    public String getName() {
      if (name != null)
        throw new IllegalStateException("the name is set");
      return name;
    }
  }

  public static class AStaticFinalFieldAfterAFinalField {
    private final String name;
    private static final String kind = "kind";

    public AStaticFinalFieldAfterAFinalField() {
      this.name = "name";
    }

    public AStaticFinalFieldAfterAFinalField(String name) {
      this.name = name;
    }

    public String getName() {
      return name;
    }

    public static String getKind() {
      return kind;
    }
  }

  public static class AStaticFinalFieldBeforeAFinalField {
    private static final String kind = "kind";
    private final String name;

    public AStaticFinalFieldBeforeAFinalField() {
      this.name = "name";
    }

    public AStaticFinalFieldBeforeAFinalField(String name) {
      this.name = name;
    }

    public String getName() {
      return name;
    }

    public static String getKind() {
      return kind;
    }
  }

  /** Classes that count the calls of their longer constructor. */
  public static final class CountsItsLongerConstructor {

    public static class TwoFinalFields {
      private static int calls;
      private final String first;
      private final String second;

      public TwoFinalFields() {
        this.first = "first";
        this.second = "second";
      }

      public TwoFinalFields(String first, String second) {
        calls++;
        this.first = first;
        this.second = second;
      }

      public String getFirst() {
        return first;
      }

      public String getSecond() {
        return second;
      }
    }

    public static class RefusingWithTwoFinalFields {
      private static int calls;
      private final String first;
      private final String second;

      public RefusingWithTwoFinalFields() {
        this.first = "first";
        this.second = "second";
      }

      public RefusingWithTwoFinalFields(String first, String second) {
        calls++;
        throw new IllegalArgumentException("refused: " + first + ", " + second);
      }

      public String getFirst() {
        return first;
      }

      public String getSecond() {
        return second;
      }
    }

    public static class NoFinalField {
      private static int calls;
      private String name;

      public NoFinalField() {
      }

      public NoFinalField(String name) {
        calls++;
        this.name = name;
      }

      public String getName() {
        return name;
      }

      public void setName(String name) {
        this.name = name;
      }
    }

    public static class AFinalFieldWithoutAGetter {
      private static int calls;
      private final String name;

      public AFinalFieldWithoutAGetter() {
        this.name = "name";
      }

      public AFinalFieldWithoutAGetter(String name) {
        calls++;
        this.name = name;
      }

      public String describe() {
        return "named " + name;
      }
    }

    public static class OnlyAStaticFinalField {
      private static final String kind = "kind";
      private static int calls;
      private String name;

      public OnlyAStaticFinalField() {
      }

      public OnlyAStaticFinalField(String name) {
        calls++;
        this.name = name;
      }

      public static String getKind() {
        return kind;
      }

      public String getName() {
        return name;
      }

      public void setName(String name) {
        this.name = name;
      }
    }

    private CountsItsLongerConstructor() {
    }
  }
}
