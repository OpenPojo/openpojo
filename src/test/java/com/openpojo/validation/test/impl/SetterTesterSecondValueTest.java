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

package com.openpojo.validation.test.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.sampleclasses.twovalues.CalledTwice;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.endsWith;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

/**
 * SetterTester gives a setter the value its field holds first, when that is one of the two it is tested with, and
 * then the other. A second value the setter refuses on that instance, by throwing or by keeping the first, is given
 * to it once more on a fresh instance. So a setter that only switches a flag on, or that may be called once, passes
 * on every seed, and one that stores a value of its own, flips its field or adds to it fails on every seed (#427).
 * A wither leaves its own instance alone, so the first value, which that instance held, shows nothing: once the
 * second value shows the setter is a wither, the instance its first call returned is looked at as well.
 */
public class SetterTesterSecondValueTest {
  private static final int SEEDS = 300;

  @Test
  public void aSetterThatOnlySwitchesItsFlagOneWayPassesOnEverySeed() {
    assertPassesOnEverySeed(SwitchesOn.class, SwitchesOnASetBoolean.class, SwitchesASetEnumOver.class,
        SwitchesOff.class, SwitchesOnAndReturnsItself.class, OrsItsArgumentIn.class);
  }

  @Test
  public void aSetterThatMayBeCalledOncePassesOnEverySeed() {
    assertPassesOnEverySeed(CalledTwice.SetterIgnoringASecondCall.class, CalledTwice.SetterRefusingASecondCall.class,
        BooleanSetOnce.class, IntSetOnce.class);
  }

  @Test
  public void aSetterThatMayBeCalledOnceOnAClassBuiltThroughItsArgumentPassesOnEverySeed() {
    assertPassesOnEverySeed(BooleanSetOnceBuiltThroughAnArgument.class,
        RefusingASecondCallBuiltThroughAnArgument.class);
  }

  @Test
  public void aSetterThatOnlySwitchesItsFlagOneWayOnAClassBuiltThroughItsArgumentPassesOnEverySeed() {
    assertPassesOnEverySeed(SwitchesOnBuiltThroughAnArgument.class, SwitchesOverBuiltThroughAnArgument.class);
  }

  @Test
  public void aFreshInstanceThatHoldsTheSecondValueIsGivenItAndThenTheFirstAndTheLogSaysSo() {
    SwitchedOnFirst.made = 0;
    final SpyAppender appender = new SpyAppender();
    appender.startCaptureForLogger(SetterTester.class);
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    try {
      new SetterTester().run(getPojoClass(SwitchedOnFirst.class));

      final List<String> lines = new ArrayList<String>();
      for (final LogEvent line : appender.getEventsForLogger(SetterTester.class))
        if (line.getMessage().startsWith("Testing Field ["))
          lines.add(line.getMessage());
      assertThat(lines.size(), is(4));
      assertThat(lines.get(0), endsWith("with value [true]"));
      assertThat(lines.get(1), endsWith("with value [false], the second value tested on the same instance"));
      assertThat(lines.get(2), endsWith("with value [false], the second value given again on a fresh instance"));
      assertThat(lines.get(3), endsWith("with value [true], the first value given after it on that fresh instance"));
    } finally {
      appender.stopCaptureForLogger(SetterTester.class);
      LoggerFactory.autoDetect();
      SwitchedOnFirst.made = 0;
    }
  }

  @Test
  public void oneFreshInstanceOfEachKindIsGivenTheSecondValueAndNoMore() {
    for (long seed = 0; seed < 64; seed++) {
      StoresNothingBuiltThroughAnArgument.calls = 0;
      try {
        Assert.assertFalse("a setter that stores nothing passed on seed " + seed,
            passes(StoresNothingBuiltThroughAnArgument.class, seed));
        assertThat("two calls on the first instance, one on a fresh one that does not hold the second value, two on"
            + " one that holds it, on seed " + seed, StoresNothingBuiltThroughAnArgument.calls, is(5));
      } finally {
        StoresNothingBuiltThroughAnArgument.calls = 0;
      }
    }
  }

  @Test
  public void aFreshInstanceThatHoldsTheSecondValueIsLookedForAsOftenAsASecondValueIsDrawn() {
    NeverStoresFalseCounted.made = 0;
    try {
      Assert.assertFalse(passes(NeverStoresFalseCounted.class, 1));
      assertThat("the first instance, and no fresh one that holds false among as many as are made",
          NeverStoresFalseCounted.made, is(1 + DifferentValues.ATTEMPTS));
    } finally {
      NeverStoresFalseCounted.made = 0;
    }
  }

  @Test
  public void whenEveryFreshInstanceHoldsTheSecondValueItsFailureOnTheFirstInstanceStands() {
    DraftThenFinal.made = 0;
    try {
      new SetterTester().run(getPojoClass(DraftThenFinal.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("]], the second value tested on the same instance:"
          + " [setPhase(..)] changed no field its class declares to the value"));
      assertThat("the first instance, and as many fresh ones as a second value is drawn for", DraftThenFinal.made,
          is(1 + DifferentValues.ATTEMPTS));
      return;
    } finally {
      DraftThenFinal.made = 0;
    }
    Assert.fail("SetterTester passed a setter it had no fresh instance to give the second value to");
  }

  @Test
  public void aFieldOfATypeWithOneValueIsGivenThatValueAndNotNullFirst() {
    assertPassesOnEverySeed(OneValueRefusingNull.class);
  }

  @Test
  public void aFirstValueOfNullStaysFirstSoTheSetterIsStillGivenTwoValues() {
    try {
      ValidatorBuilder.create().with(new SetterTester()).withRandomGenerator(new NullThenTheLabelHeld()).build()
          .validate(getPojoClass(StoresNothingOverALabel.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Setter test failed, non equal value for field="));
      return;
    }
    Assert.fail("SetterTester gave a setter that stores nothing the value its field holds and no other");
  }

  @Test
  public void aHeldValueWhoseEqualsFailsIsAFailureOfItsFieldAndTheNextFieldIsStillTested() {
    HoldsALabelThatCannotBeCompared.countSet = 0;
    try {
      new SetterTester().run(getPojoClass(HoldsALabelThatCannotBeCompared.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("equals() asked about"));
      assertThat("the field after it was given its two values", HoldsALabelThatCannotBeCompared.countSet, is(2));
      return;
    } finally {
      HoldsALabelThatCannotBeCompared.countSet = 0;
    }
    Assert.fail("SetterTester passed a class whose field holds a value that fails when it is compared");
  }

  @Test
  public void aSetterThatFlipsItsFieldFailsOnEverySeed() {
    assertFailsOnEverySeed(Flips.class);
  }

  @Test
  public void aSetterThatAddsToItsFieldFailsOnEverySeed() {
    assertFailsOnEverySeed(AddsToItsNumber.class, AppendsToItsText.class, AddsToItsList.class);
  }

  @Test
  public void aSetterThatKeepsTheCollectionItIsGivenFirstAndAddsLaterOnesToItFailsOnEverySeed() {
    assertFailsOnEverySeed(KeepsItsFirstListAndAddsToIt.class, KeepsItsFirstMapAndPutsIntoIt.class);
  }

  @Test
  public void aCollectionThatMayBeSetOncePassesOnEverySeed() {
    assertPassesOnEverySeed(ListSetOnce.class, MapSetOnce.class);
  }

  @Test
  public void aSetterThatCanNeverStoreOneOfTheTwoValuesFailsOnEverySeed() {
    assertFailsOnEverySeed(NeverStoresTrue.class, NeverStoresFalse.class, AlwaysStoresTrueOverTrue.class,
        AlwaysStoresTrueBuiltThroughAnArgument.class);
  }

  @Test
  public void aSecondValueThatThrowsOnAFreshInstanceTooFailsWithWhatItThrew() {
    try {
      new SetterTester().run(getPojoClass(ThrowsForAllButItsFirstPhase.class));
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("threw java.lang.IllegalArgumentException: only DRAFT,"
          + " the second value tested on the same instance"));
      return;
    }
    Assert.fail("SetterTester passed a setter that throws for every phase but the one its field holds");
  }

  @Test
  public void aSetterWhoseClassCannotBeMadeAgainKeepsTheFailureOfItsSecondValue() {
    MadeOnce.made = 0;
    try {
      new SetterTester().run(getPojoClass(MadeOnce.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("]], the second value tested on the same instance:"
          + " [setId(..)] changed no field its class declares to the value"));
      assertThat("the second instance was asked for", MadeOnce.made, is(2));
      return;
    } finally {
      MadeOnce.made = 0;
    }
    Assert.fail("SetterTester passed a setter it could not give its second value on a fresh instance");
  }

  @Test
  public void aSecondValueGivenAgainOnAFreshInstanceSaysSoInTheLog() {
    final SpyAppender appender = new SpyAppender();
    appender.startCaptureForLogger(SetterTester.class);
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    try {
      new SetterTester().run(getPojoClass(IntSetOnce.class));

      final List<LogEvent> lines = appender.getEventsForLogger(SetterTester.class);
      assertThat("the first value, the second, and the second again", lines.size(), is(3));
      assertThat(lines.get(0).getMessage(), not(containsString("the second value")));
      assertThat(lines.get(1).getMessage(), endsWith("], the second value tested on the same instance"));
      assertThat(lines.get(2).getMessage(), endsWith("], the second value given again on a fresh instance"));
    } finally {
      appender.stopCaptureForLogger(SetterTester.class);
      LoggerFactory.autoDetect();
    }
  }

  @Test
  public void aFreshInstanceThatCannotBeMadeIsSaidInTheLogWithItsCause() {
    MadeOnce.made = 0;
    try {
      final String line = theLineOnAFreshInstanceOfAFailingRunOn(MadeOnce.class);
      assertThat(line, containsString("was not given its second value again: a fresh instance could not be made"));
      assertThat(line, containsString("made already"));
    } finally {
      MadeOnce.made = 0;
    }
  }

  @Test
  public void aFreshInstanceThatHoldsTheSecondValueAndRefusesTheFirstIsSaidInTheLog() {
    DraftThenFinal.made = 0;
    try {
      assertThat(theLineOnAFreshInstanceOfAFailingRunOn(DraftThenFinal.class), containsString("did not take its"
          + " second value on a fresh instance that held it already: ["));
    } finally {
      DraftThenFinal.made = 0;
    }
  }

  /**
   * @return the one line SetterTester logs about why a fresh instance gave no answer, while it fails the class.
   */
  private static String theLineOnAFreshInstanceOfAFailingRunOn(final Class<?> type) {
    final SpyAppender appender = new SpyAppender();
    appender.startCaptureForLogger(SetterTester.class);
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    try {
      new SetterTester().run(getPojoClass(type));
    } catch (AssertionError expected) {
      final List<String> onAFreshInstance = new ArrayList<String>();
      for (final LogEvent line : appender.getEventsForLogger(SetterTester.class))
        if (line.getMessage().startsWith("Field [") && line.getMessage().contains("fresh instance"))
          onAFreshInstance.add(line.getMessage());
      assertThat(onAFreshInstance.size(), is(1));
      return onAFreshInstance.get(0);
    } finally {
      appender.stopCaptureForLogger(SetterTester.class);
      LoggerFactory.autoDetect();
    }
    Assert.fail("SetterTester passed " + type.getName());
    return null;
  }

  @Test
  public void aFirstValueTheSetterThrowsForIsNotGivenAFreshInstance() {
    ThrowsForEveryValue.made = 0;
    try {
      new SetterTester().run(getPojoClass(ThrowsForEveryValue.class));
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("threw java.lang.IllegalArgumentException: no value is taken"));
      assertThat(expected.getMessage(), not(containsString("the second value")));
      assertThat("one instance, the one the first value went to", ThrowsForEveryValue.made, is(1));
      return;
    } finally {
      ThrowsForEveryValue.made = 0;
    }
    Assert.fail("SetterTester passed a setter that throws for every value");
  }

  @Test
  public void aStaticFieldsSetterThatMayBeCalledOnceFailsAsAFreshInstanceSharesItsField() {
    SharedSetOnce.shared = null;
    try {
      new SetterTester().run(getPojoClass(SharedSetOnce.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("]], the second value tested on the same instance:"
          + " [setShared(..)] changed no field its class declares to the value"));
      return;
    } finally {
      SharedSetOnce.shared = null;
    }
    Assert.fail("SetterTester passed a static field's setter that takes one value for the whole class");
  }

  @Test
  public void aFreshInstanceIsMadeOnlyForASecondValueTheSetterRefused() {
    Counted.made = 0;
    CountedSetOnce.made = 0;
    try {
      new SetterTester().run(getPojoClass(Counted.class));
      new SetterTester().run(getPojoClass(CountedSetOnce.class));
      assertThat("a setter that takes both values needs one instance", Counted.made, is(1));
      assertThat("a setter that may be called once needs a second", CountedSetOnce.made, is(2));
    } finally {
      Counted.made = 0;
      CountedSetOnce.made = 0;
    }
  }

  @Test
  public void aWitherThatReturnsTheSameCopyWhateverItIsGivenFailsOnEverySeed() {
    assertFailsOnEverySeed(WitherAlwaysActive.class, WitherNeverActive.class, WitherAlwaysDraft.class,
        WitherOfAFieldThatIsNotFinalAlwaysActive.class);
  }

  @Test
  public void aWitherThatIsWrongOnlyForTheValueItsInstanceHoldsFailsOnEverySeed() {
    assertFailsOnEverySeed(WitherWrongWhenNothingChanges.class);
  }

  @Test
  public void aWitherThatReturnsItsFirstCopyAgainIsNotGivenAFreshInstance() {
    assertFailsOnEverySeed(WitherReturningItsFirstCopy.class);
  }

  @Test
  public void aWitherWrongForItsFirstValueFailsWithoutTheWordsOfTheSecond() {
    try {
      new SetterTester().run(getPojoClass(WitherWrongWhenNothingChanges.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Wither test failed, non equal value on the instance it"
          + " returned for field="));
      assertThat(expected.getMessage(), not(containsString("the second value")));
      return;
    }
    Assert.fail("SetterTester passed a wither that returns the wrong copy for the value its instance holds");
  }

  @Test
  public void correctWithersPassOnEverySeed() {
    assertPassesOnEverySeed(Wither.class, WitherReturningItselfWhenNothingChanges.class,
        WitherOfAFieldThatIsNotFinal.class);
  }

  @Test
  public void aSetterThatStoresItsValueAndReturnsAnotherInstancePassesOnEverySeed() {
    assertPassesOnEverySeed(ReturnsItsRoot.class, ReturnsANewInstance.class, FillsItsFinalListAndReturnsItsRoot.class);
  }

  private static void assertFailsOnEverySeed(final Class<?>... types) {
    for (final Class<?> type : types) {
      final List<Long> passing = new ArrayList<Long>();
      for (long seed = 0; seed < SEEDS; seed++)
        if (passes(type, seed))
          passing.add(seed);
      assertThat(type.getName() + " passed SetterTester on some seeds", passing, is(Collections.<Long>emptyList()));
    }
  }

  private static void assertPassesOnEverySeed(final Class<?>... types) {
    for (final Class<?> type : types) {
      final List<Long> failing = new ArrayList<Long>();
      for (long seed = 0; seed < SEEDS; seed++)
        if (!passes(type, seed))
          failing.add(seed);
      assertThat(type.getName() + " failed SetterTester on some seeds", failing, is(Collections.<Long>emptyList()));
    }
  }

  private static boolean passes(final Class<?> type, final long seed) {
    try {
      ValidatorBuilder.create().with(new SetterTester()).withSeed(seed).build().validate(getPojoClass(type));
      return true;
    } catch (AssertionError failure) {
      return false;
    } catch (ReflectionException thrown) {
      return false;
    }
  }

  public enum Phase { DRAFT, FINAL }

  public enum Sole { ONLY }

  public static class Label {
    private final String text;

    public Label(String text) {
      this.text = text;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof Label && ((Label) other).text.equals(text);
    }

    @Override
    public int hashCode() {
      return text.hashCode();
    }
  }

  /** Gives null for the first Label asked of it, and after that one equal to the Label the field below holds. */
  public static class NullThenTheLabelHeld implements RandomGenerator {
    private boolean asked;

    public Collection<Class<?>> getTypes() {
      return Collections.<Class<?>>singletonList(Label.class);
    }

    public Object doGenerate(Class<?> type) {
      if (asked)
        return new Label("held");
      asked = true;
      return null;
    }
  }

  /** As a type whose equals() asserts something of what it is compared with, in a test run with assertions on. */
  public static class HoldsALabelThatCannotBeCompared {
    private static int countSet;
    private Label label = new Label("held") {
      @Override
      public boolean equals(Object other) {
        throw new AssertionError("equals() asked about " + other);
      }

      @Override
      public int hashCode() {
        return 1;
      }
    };
    private int count;

    public Label getLabel() {
      return label;
    }

    public void setLabel(Label label) {
      this.label = label;
    }

    public int getCount() {
      return count;
    }

    public void setCount(int count) {
      countSet++;
      this.count = count;
    }
  }

  public static class StoresNothingOverALabel {
    private Label label = new Label("held");

    public Label getLabel() {
      return label;
    }

    public void setLabel(Label label) {
    }
  }

  /** No second value can be made of its type, and its field holds null, which its setter refuses. */
  public static class OneValueRefusingNull {
    private Sole sole;

    public Sole getSole() {
      return sole;
    }

    public void setSole(Sole sole) {
      if (sole == null)
        throw new NullPointerException("sole");
      this.sole = sole;
    }
  }

  /** The class of #427: once deleted, never undeleted. */
  public static class SwitchesOn {
    private boolean deleted;

    public boolean isDeleted() {
      return deleted;
    }

    public void setDeleted(boolean deleted) {
      if (deleted)
        this.deleted = true;
    }
  }

  public static class SwitchesOnASetBoolean {
    private Boolean archived = Boolean.FALSE;

    public Boolean getArchived() {
      return archived;
    }

    public void setArchived(Boolean archived) {
      if (Boolean.TRUE.equals(archived))
        this.archived = archived;
    }
  }

  public static class SwitchesASetEnumOver {
    private Phase phase = Phase.DRAFT;

    public Phase getPhase() {
      return phase;
    }

    public void setPhase(Phase phase) {
      if (phase == Phase.FINAL)
        this.phase = phase;
    }
  }

  public static class SwitchesOff {
    private boolean enabled = true;

    public boolean isEnabled() {
      return enabled;
    }

    public void setEnabled(boolean enabled) {
      if (!enabled)
        this.enabled = false;
    }
  }

  public static class SwitchesOnAndReturnsItself {
    private boolean deleted;

    public boolean isDeleted() {
      return deleted;
    }

    public SwitchesOnAndReturnsItself setDeleted(boolean deleted) {
      if (deleted)
        this.deleted = true;
      return this;
    }
  }

  public static class OrsItsArgumentIn {
    private boolean dirty;

    public boolean isDirty() {
      return dirty;
    }

    public void setDirty(boolean dirty) {
      this.dirty |= dirty;
    }
  }

  public static class BooleanSetOnce {
    private boolean open;
    private boolean decided;

    public boolean isOpen() {
      return open;
    }

    public void setOpen(boolean open) {
      if (!decided) {
        this.open = open;
        decided = true;
      }
    }
  }

  public static class IntSetOnce {
    private int count;

    public int getCount() {
      return count;
    }

    public void setCount(int count) {
      if (this.count == 0)
        this.count = count;
    }
  }

  /** Each instance starts with a random value, so a fresh one may hold the value the first one refused. */
  public static class BooleanSetOnceBuiltThroughAnArgument {
    private boolean open;
    private boolean decided;

    public BooleanSetOnceBuiltThroughAnArgument(boolean open) {
      this.open = open;
    }

    public boolean isOpen() {
      return open;
    }

    public void setOpen(boolean open) {
      if (!decided) {
        this.open = open;
        decided = true;
      }
    }
  }

  public static class RefusingASecondCallBuiltThroughAnArgument {
    private Phase phase;
    private boolean decided;

    public RefusingASecondCallBuiltThroughAnArgument(Phase phase) {
      this.phase = phase;
    }

    public Phase getPhase() {
      return phase;
    }

    public void setPhase(Phase phase) {
      if (decided)
        throw new IllegalStateException("phase is already set");
      this.phase = phase;
      decided = true;
    }
  }

  /** May be set once. The first instance made holds DRAFT and every later one FINAL, the value the first refuses. */
  public static class DraftThenFinal {
    private static int made;
    private Phase phase;
    private boolean decided;

    public DraftThenFinal() {
      phase = made++ == 0 ? Phase.DRAFT : Phase.FINAL;
    }

    public Phase getPhase() {
      return phase;
    }

    public void setPhase(Phase phase) {
      if (!decided) {
        this.phase = phase;
        decided = true;
      }
    }
  }

  /** Built with the flag set, an instance cannot show the other value taken: a fresh one that starts unset can. */
  public static class SwitchesOnBuiltThroughAnArgument {
    private boolean deleted;

    public SwitchesOnBuiltThroughAnArgument(boolean deleted) {
      this.deleted = deleted;
    }

    public boolean isDeleted() {
      return deleted;
    }

    public void setDeleted(boolean deleted) {
      if (deleted)
        this.deleted = true;
    }
  }

  public static class SwitchesOverBuiltThroughAnArgument {
    private Phase phase;

    public SwitchesOverBuiltThroughAnArgument(Phase phase) {
      this.phase = phase;
    }

    public Phase getPhase() {
      return phase;
    }

    public void setPhase(Phase phase) {
      if (phase == Phase.FINAL)
        this.phase = phase;
    }
  }

  /** The first instance made is switched on, and every later one is not. */
  public static class SwitchedOnFirst {
    private static int made;
    private boolean on = made++ == 0;

    public boolean isOn() {
      return on;
    }

    public void setOn(boolean on) {
      if (on)
        this.on = true;
    }
  }

  public static class StoresNothingBuiltThroughAnArgument {
    private static int calls;
    private boolean on;

    public StoresNothingBuiltThroughAnArgument(boolean on) {
      this.on = on;
    }

    public boolean isOn() {
      return on;
    }

    public void setOn(boolean on) {
      calls++;
    }
  }

  public static class NeverStoresFalseCounted {
    private static int made;
    private boolean enabled = true;

    public NeverStoresFalseCounted() {
      made++;
    }

    public boolean isEnabled() {
      return enabled;
    }

    public void setEnabled(boolean enabled) {
      if (enabled)
        this.enabled = true;
    }
  }

  public static class Flips {
    private boolean on;

    public boolean isOn() {
      return on;
    }

    public void setOn(boolean on) {
      this.on = !this.on;
    }
  }

  public static class AddsToItsNumber {
    private int count;

    public int getCount() {
      return count;
    }

    public void setCount(int count) {
      this.count += count;
    }
  }

  public static class AppendsToItsText {
    private String name = "";

    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = this.name + name;
    }
  }

  /** The list the field holds is the same object before and after the call. */
  public static class AddsToItsList {
    private List<String> items = new ArrayList<String>();

    public List<String> getItems() {
      return items;
    }

    public void setItems(List<String> items) {
      this.items.addAll(items);
    }
  }

  /**
   * The field holds the very list the first call was given, so after the second call it still equals "the first
   * value": the list has grown, which is how SetterTester knows it was not kept.
   */
  public static class KeepsItsFirstListAndAddsToIt {
    private List<String> items;

    public List<String> getItems() {
      return items;
    }

    public void setItems(List<String> items) {
      if (this.items == null)
        this.items = items;
      else
        this.items.addAll(items);
    }
  }

  public static class KeepsItsFirstMapAndPutsIntoIt {
    private Map<String, Integer> counts;

    public Map<String, Integer> getCounts() {
      return counts;
    }

    public void setCounts(Map<String, Integer> counts) {
      if (this.counts == null)
        this.counts = counts;
      else
        this.counts.putAll(counts);
    }
  }

  public static class ListSetOnce {
    private List<String> items;

    public List<String> getItems() {
      return items;
    }

    public void setItems(List<String> items) {
      if (this.items == null)
        this.items = items;
    }
  }

  public static class MapSetOnce {
    private Map<String, Integer> counts;

    public Map<String, Integer> getCounts() {
      return counts;
    }

    public void setCounts(Map<String, Integer> counts) {
      if (this.counts == null)
        this.counts = counts;
    }
  }

  public static class NeverStoresTrue {
    private boolean deleted;

    public boolean isDeleted() {
      return deleted;
    }

    public void setDeleted(boolean deleted) {
      if (!deleted)
        this.deleted = false;
    }
  }

  public static class NeverStoresFalse {
    private boolean enabled = true;

    public boolean isEnabled() {
      return enabled;
    }

    public void setEnabled(boolean enabled) {
      if (enabled)
        this.enabled = true;
    }
  }

  public static class AlwaysStoresTrueOverTrue {
    private boolean enabled = true;

    public boolean isEnabled() {
      return enabled;
    }

    public void setEnabled(boolean enabled) {
      this.enabled = true;
    }
  }

  /** Each instance starts with a random value, so a fresh one may hold the value the first one refused. */
  public static class AlwaysStoresTrueBuiltThroughAnArgument {
    private boolean enabled;

    public AlwaysStoresTrueBuiltThroughAnArgument(boolean enabled) {
      this.enabled = enabled;
    }

    public boolean isEnabled() {
      return enabled;
    }

    public void setEnabled(boolean enabled) {
      this.enabled = true;
    }
  }

  public static class ThrowsForAllButItsFirstPhase {
    private Phase phase = Phase.DRAFT;

    public Phase getPhase() {
      return phase;
    }

    public void setPhase(Phase phase) {
      if (phase != Phase.DRAFT)
        throw new IllegalArgumentException("only DRAFT");
      this.phase = phase;
    }
  }

  /** May be set once, and its class can be made once: the second constructor call throws. */
  public static class MadeOnce {
    private static int made;
    private String id;

    public MadeOnce() {
      if (++made > 1)
        throw new IllegalStateException("made already");
    }

    public String getId() {
      return id;
    }

    public void setId(String id) {
      if (this.id == null)
        this.id = id;
    }
  }

  public static class ThrowsForEveryValue {
    private static int made;
    private String id;

    public ThrowsForEveryValue() {
      made++;
    }

    public String getId() {
      return id;
    }

    public void setId(String id) {
      throw new IllegalArgumentException("no value is taken");
    }
  }

  /** The field belongs to the class, so a fresh instance holds what the first one was given. */
  public static class SharedSetOnce {
    private static String shared;

    public static String getShared() {
      return shared;
    }

    public static void setShared(String shared) {
      if (SharedSetOnce.shared == null)
        SharedSetOnce.shared = shared;
    }
  }

  public static class Counted {
    private static int made;
    private boolean on;

    public Counted() {
      made++;
    }

    public boolean isOn() {
      return on;
    }

    public void setOn(boolean on) {
      this.on = on;
    }
  }

  public static class CountedSetOnce {
    private static int made;
    private String id;

    public CountedSetOnce() {
      made++;
    }

    public String getId() {
      return id;
    }

    public void setId(String id) {
      if (this.id == null)
        this.id = id;
    }
  }

  /** The wither of #427: it ignores its argument. */
  public static final class WitherAlwaysActive {
    private final boolean active;

    public WitherAlwaysActive(boolean active) {
      this.active = active;
    }

    public boolean isActive() {
      return active;
    }

    public WitherAlwaysActive setActive(boolean active) {
      return new WitherAlwaysActive(true);
    }
  }

  public static final class WitherNeverActive {
    private final boolean active;

    public WitherNeverActive(boolean active) {
      this.active = active;
    }

    public boolean isActive() {
      return active;
    }

    public WitherNeverActive setActive(boolean active) {
      return new WitherNeverActive(false);
    }
  }

  public static final class WitherAlwaysDraft {
    private final Phase phase;

    public WitherAlwaysDraft(Phase phase) {
      this.phase = phase;
    }

    public Phase getPhase() {
      return phase;
    }

    public WitherAlwaysDraft setPhase(Phase phase) {
      return new WitherAlwaysDraft(Phase.DRAFT);
    }
  }

  public static class WitherOfAFieldThatIsNotFinalAlwaysActive {
    private boolean active;

    public WitherOfAFieldThatIsNotFinalAlwaysActive() {
    }

    private WitherOfAFieldThatIsNotFinalAlwaysActive(boolean active) {
      this.active = active;
    }

    public boolean isActive() {
      return active;
    }

    public WitherOfAFieldThatIsNotFinalAlwaysActive setActive(boolean active) {
      return new WitherOfAFieldThatIsNotFinalAlwaysActive(true);
    }
  }

  /** Right for a value its instance does not hold; for the one it holds it returns a copy with the other. */
  public static final class WitherWrongWhenNothingChanges {
    private final boolean active;

    public WitherWrongWhenNothingChanges(boolean active) {
      this.active = active;
    }

    public boolean isActive() {
      return active;
    }

    public WitherWrongWhenNothingChanges setActive(boolean active) {
      return new WitherWrongWhenNothingChanges(active == this.active ? !active : active);
    }
  }

  /** Its second value fails on the instance and would pass on a fresh one, which only a setter is given. */
  public static final class WitherReturningItsFirstCopy {
    private final boolean active;
    private WitherReturningItsFirstCopy firstCopy;

    public WitherReturningItsFirstCopy(boolean active) {
      this.active = active;
    }

    public boolean isActive() {
      return active;
    }

    public WitherReturningItsFirstCopy setActive(boolean active) {
      if (firstCopy == null)
        firstCopy = new WitherReturningItsFirstCopy(active);
      return firstCopy;
    }
  }

  public static final class Wither {
    private final boolean active;
    private final Phase phase;

    public Wither(boolean active, Phase phase) {
      this.active = active;
      this.phase = phase;
    }

    public boolean isActive() {
      return active;
    }

    public Wither setActive(boolean active) {
      return new Wither(active, phase);
    }

    public Phase getPhase() {
      return phase;
    }

    public Wither setPhase(Phase phase) {
      return new Wither(active, phase);
    }
  }

  public static final class WitherReturningItselfWhenNothingChanges {
    private final boolean active;

    public WitherReturningItselfWhenNothingChanges(boolean active) {
      this.active = active;
    }

    public boolean isActive() {
      return active;
    }

    public WitherReturningItselfWhenNothingChanges setActive(boolean active) {
      return active == this.active ? this : new WitherReturningItselfWhenNothingChanges(active);
    }
  }

  public static class WitherOfAFieldThatIsNotFinal {
    private boolean active;

    public WitherOfAFieldThatIsNotFinal() {
    }

    private WitherOfAFieldThatIsNotFinal(boolean active) {
      this.active = active;
    }

    public boolean isActive() {
      return active;
    }

    public WitherOfAFieldThatIsNotFinal setActive(boolean active) {
      return new WitherOfAFieldThatIsNotFinal(active);
    }
  }

  /** A setter, not a wither: it stores its value. Its root holds values of its own. */
  public static class ReturnsItsRoot {
    private ReturnsItsRoot root;
    private boolean visible;
    private Phase phase;

    public ReturnsItsRoot(boolean visible, Phase phase) {
      this.visible = visible;
      this.phase = phase;
    }

    public ReturnsItsRoot getRoot() {
      return root;
    }

    public void setRoot(ReturnsItsRoot root) {
      this.root = root;
    }

    public boolean isVisible() {
      return visible;
    }

    public ReturnsItsRoot setVisible(boolean visible) {
      this.visible = visible;
      return root == null ? this : root;
    }

    public Phase getPhase() {
      return phase;
    }

    public ReturnsItsRoot setPhase(Phase phase) {
      this.phase = phase;
      return root == null ? this : root;
    }
  }

  public static class ReturnsANewInstance {
    private boolean on;

    public boolean isOn() {
      return on;
    }

    public ReturnsANewInstance setOn(boolean on) {
      this.on = on;
      return new ReturnsANewInstance();
    }
  }

  /** The field is final and the setter is no wither: it fills the list its field holds. */
  public static class FillsItsFinalListAndReturnsItsRoot {
    private final List<String> items = new ArrayList<String>();
    private FillsItsFinalListAndReturnsItsRoot root = this;

    public List<String> getItems() {
      return items;
    }

    public FillsItsFinalListAndReturnsItsRoot setItems(List<String> items) {
      this.items.clear();
      this.items.addAll(items);
      return root == this ? new FillsItsFinalListAndReturnsItsRoot() : root;
    }
  }
}
