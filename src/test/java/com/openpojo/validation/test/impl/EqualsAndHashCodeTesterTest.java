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

import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoDispatchingHashCodeAndEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ABrokenCachedHashCode;
import com.openpojo.validation.test.impl.sampleclasses.equality.ABusinessValueWithKeys;
import com.openpojo.validation.test.impl.sampleclasses.equality.ACachedHashCode;
import com.openpojo.validation.test.impl.sampleclasses.equality.AChildIgnoringItsOwnName;
import com.openpojo.validation.test.impl.sampleclasses.equality.ACircle;
import com.openpojo.validation.test.impl.sampleclasses.equality.AClampedCount;
import com.openpojo.validation.test.impl.sampleclasses.equality.AConstructorTakingAnUnmakeableSource;
import com.openpojo.validation.test.impl.sampleclasses.equality.ACountFromAStart;
import com.openpojo.validation.test.impl.sampleclasses.equality.ACountThatStopsVaryingOnceCompared;
import com.openpojo.validation.test.impl.sampleclasses.equality.AFieldLeftOutOfEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.AFieldWithOneValue;
import com.openpojo.validation.test.impl.sampleclasses.equality.AFinalFieldWithNoBinding;
import com.openpojo.validation.test.impl.sampleclasses.equality.AGeneratedId;
import com.openpojo.validation.test.impl.sampleclasses.equality.AGeneratedIdHashedByCalls;
import com.openpojo.validation.test.impl.sampleclasses.equality.AGeneratedIdIgnoredComparingAStringWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ALabelledList;
import com.openpojo.validation.test.impl.sampleclasses.equality.ALabelledTimestamp;
import com.openpojo.validation.test.impl.sampleclasses.equality.ALockedComparingAStringWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ASequenceNumber;
import com.openpojo.validation.test.impl.sampleclasses.equality.AShape;
import com.openpojo.validation.test.impl.sampleclasses.equality.ASkippedMutableArrayFromTheConstructor;
import com.openpojo.validation.test.impl.sampleclasses.equality.AValueWithACopyConstructor;
import com.openpojo.validation.test.impl.sampleclasses.equality.AValueWithACopyConstructorShorterThanTheOther;
import com.openpojo.validation.test.impl.sampleclasses.equality.AValueWithConstructorsOfOneLength;
import com.openpojo.validation.test.impl.sampleclasses.equality.AcceptsOnlyTheFirstBoxOfEachValue;
import com.openpojo.validation.test.impl.sampleclasses.equality.AnAbstractComparingAStringWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.AnAbstractCounter;
import com.openpojo.validation.test.impl.sampleclasses.equality.AnAbstractEqualityContract;
import com.openpojo.validation.test.impl.sampleclasses.equality.AnAbstractList;
import com.openpojo.validation.test.impl.sampleclasses.equality.AnAbstractToStringComparingAStringWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.AnAbstractValue;
import com.openpojo.validation.test.impl.sampleclasses.equality.AnAddress;
import com.openpojo.validation.test.impl.sampleclasses.equality.AsymmetricEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ChildForgettingSuperEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ChildOfANullUnsafeParent;
import com.openpojo.validation.test.impl.sampleclasses.equality.ComparesABigDecimalWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ComparesABigIntegerWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ComparesADateWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ComparesAListWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ComparesALongWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ComparesAStringWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.ComparesAnArrayWithDoubleEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.DerivesALabelFromANumber;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualInstancesWithDifferentHashCodes;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualOneWayWhenCountDiffers;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualToAnotherType;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualToNull;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualsCastsWithoutChecking;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualsInheritedFromItsParent;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualsNullThrows;
import com.openpojo.validation.test.impl.sampleclasses.equality.EqualsThrowsWhenCountDiffers;
import com.openpojo.validation.test.impl.sampleclasses.equality.FinalFieldsAssignedByDifferentConstructors;
import com.openpojo.validation.test.impl.sampleclasses.equality.HandWrittenEquality;
import com.openpojo.validation.test.impl.sampleclasses.equality.HashCodeChangesOnEachCall;
import com.openpojo.validation.test.impl.sampleclasses.equality.HashCodeThrows;
import com.openpojo.validation.test.impl.sampleclasses.equality.HashCodeUsesAFieldEqualsIgnores;
import com.openpojo.validation.test.impl.sampleclasses.equality.HashesItsSequenceNumber;
import com.openpojo.validation.test.impl.sampleclasses.equality.HoldsAFinalNestedBean;
import com.openpojo.validation.test.impl.sampleclasses.equality.HoldsAFinalSingleConstantEnum;
import com.openpojo.validation.test.impl.sampleclasses.equality.HoldsANestedBean;
import com.openpojo.validation.test.impl.sampleclasses.equality.HoldsAValueWithANullUnsafeEquals;
import com.openpojo.validation.test.impl.sampleclasses.equality.IdeGeneratedEquality;
import com.openpojo.validation.test.impl.sampleclasses.equality.IgnoresItsArgument;
import com.openpojo.validation.test.impl.sampleclasses.equality.ImmutableValue;
import com.openpojo.validation.test.impl.sampleclasses.equality.NoEqualsOverride;
import com.openpojo.validation.test.impl.sampleclasses.equality.RejectsNewInstancesOnceHashed;
import com.openpojo.validation.test.impl.sampleclasses.equality.RejectsWithACyclicCauseOnceHashed;
import com.openpojo.validation.test.impl.sampleclasses.equality.ThrowsWhenAbstractCountsDiffer;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.MatcherAssert.assertThat;

public class EqualsAndHashCodeTesterTest {

  @Test
  public void passesOnCorrectEqualsAndHashCode() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester(), HandWrittenEquality.class,
        IdeGeneratedEquality.class, ImmutableValue.class, EqualsInheritedFromItsParent.class,
        ABusinessPojoDispatchingHashCodeAndEquals.class, AnAbstractValue.class, ChildOfANullUnsafeParent.class,
        HoldsAValueWithANullUnsafeEquals.class);
  }

  @Test
  public void passesStrictlyWhenEveryFieldTakesPartInEquals() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester().strict(), HandWrittenEquality.class,
        IdeGeneratedEquality.class, ImmutableValue.class, ACircle.class);
  }

  @Test
  public void failsWhenHashCodeUsesAFieldEqualsIgnores() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), HashCodeUsesAFieldEqualsIgnores.class),
        containsString("hashCode() changed with field [note], which equals() ignores"));
  }

  @Test
  public void failsWhenEqualInstancesHaveDifferentHashCodes() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualInstancesWithDifferentHashCodes.class),
        containsString("equal instances have different hashCode() values"));
  }

  @Test
  public void failsWhenEqualsNullIsTrue() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualToNull.class),
        containsString("equals(null) returned true"));
  }

  @Test
  public void failsWhenEqualsNullThrows() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualsNullThrows.class),
        containsString("equals(null) threw java.lang.NullPointerException"));
  }

  @Test
  public void failsWhenEqualsIsNotSymmetric() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), AsymmetricEquals.class),
        containsString("equals() is not symmetric: an instance built from"));
  }

  @Test
  public void reportsAFieldLeftOutOfEquals() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), AFieldLeftOutOfEquals.class);

    LogEvent report = eventContaining(events, "equals() ignores [comment]");
    Assert.assertEquals(LogEvent.Priority.INFO, report.getPriority());
    assertThat(report.getMessage(), containsString("takes part in equals(): [name]"));
  }

  @Test
  public void strictlyFailsOnAFieldLeftOutOfEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), AFieldLeftOutOfEquals.class),
        containsString("field [comment] does not take part in equals()"));
  }

  @Test
  public void strictlyPassesWhenTheFieldLeftOutIsExempt() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("comment").strict(),
        AFieldLeftOutOfEquals.class);
  }

  @Test
  public void warnsAboutAFinalFieldItCouldNotVary() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), AFinalFieldWithNoBinding.class);

    LogEvent warning = eventContaining(events, "could not vary field [upper]");
    Assert.assertEquals(LogEvent.Priority.WARN, warning.getPriority());
  }

  @Test
  public void strictlyFailsOnAFinalFieldItCouldNotVary() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), AFinalFieldWithNoBinding.class),
        containsString("could not vary field [upper]"));
  }

  @Test
  public void strictlyPassesWhenTheFieldItCouldNotVaryIsExempt() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("upper").strict(),
        AFinalFieldWithNoBinding.class);
  }

  @Test
  public void skipsAClassThatKeepsIdentityEquality() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester().strict(), NoEqualsOverride.class);
  }

  @Test
  public void failsWhenEqualsIsTrueForAnotherType() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualToAnotherType.class),
        containsString("equals(an instance of another type) returned true"));
  }

  @Test
  public void failsWhenEqualsThrowsForAnotherType() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualsCastsWithoutChecking.class),
        containsString("equals(an instance of another type) threw java.lang.ClassCastException"));
  }

  @Test
  public void failsWhenHashCodeChangesOnAnUnchangedInstance() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), HashCodeChangesOnEachCall.class),
        containsString("hashCode() returned different values for the same unchanged instance"));
  }

  @Test
  public void failsWhenHashCodeChangesOnAnUnchangedInstanceThatNoOtherInstanceEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), AGeneratedIdHashedByCalls.class),
        containsString("hashCode() returned different values for the same unchanged instance"));
  }

  @Test
  public void failsWhenEqualsComparesAReferenceFieldWithDoubleEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ComparesAStringWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsHoldsOneWayForAFieldThatDiffers() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualOneWayWhenCountDiffers.class),
        containsString("equals() is not symmetric when field [count] differs"));
  }

  @Test
  public void variesInheritedFields() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), ChildForgettingSuperEquals.class),
        containsString("field [name] does not take part in equals()"));
  }

  @Test
  public void warnsAboutAFinalFieldAssignedByAnotherConstructor() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(),
        FinalFieldsAssignedByDifferentConstructors.class);

    assertThat(eventContaining(events, "could not vary field [b]").getMessage(),
        containsString("assigned by another constructor"));
  }

  @Test
  public void warnsAboutAFieldWhoseTypeHasOneValue() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), AFieldWithOneValue.class);

    assertThat(eventContaining(events, "could not vary field [kind]").getMessage(),
        containsString("no second value of its type: [" + AFieldWithOneValue.OnlyKind.class.getName()
            + "] has one constant"));
  }

  @Test
  public void strictlySaysWhyItCouldNotVaryANestedBeanWhoseRandomValuesAreAllEqual() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), HoldsANestedBean.class),
        containsString("could not vary field [address], so whether it takes part in equals() is not checked: no second"
            + " value of its type: none of the 20 random values made for [" + AnAddress.class.getName() + "] differed"
            + " from the one it holds; a RandomGenerator registered for that type can make different ones"));
  }

  @Test
  public void failsWhenEqualsComparesAFieldWithDoubleEqualsInAnAbstractClassWithAGeneratedMethod() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), AnAbstractComparingAStringWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesAFieldWithDoubleEqualsInAClassWithALockOfItsOwn() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ALockedComparingAStringWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesAFieldWithDoubleEqualsInAClassWithAGeneratedFieldEqualsIgnores() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), AGeneratedIdIgnoredComparingAStringWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
    assertThat(failureOf(new EqualsAndHashCodeTester("id").strict(),
        AGeneratedIdIgnoredComparingAStringWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesAFieldWithDoubleEqualsInAnAbstractClassWithAnAbstractToString() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), AnAbstractToStringComparingAStringWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesAnArrayFieldWithDoubleEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ComparesAnArrayWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesABoxedFieldWithDoubleEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ComparesALongWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsOnACachedHashCodeItIsNotTold() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ACachedHashCode.class),
        containsString("hashCode() changed with field [hash], which equals() ignores"));
  }

  @Test
  public void leavesASkippedFieldAtItsConstructedValue() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("hash").strict(), ACachedHashCode.class);
    assertThat(failureOf(new EqualsAndHashCodeTester("hash"), ABrokenCachedHashCode.class),
        containsString("equal instances have different hashCode() values"));
  }

  @Test
  public void strictlyFailsOnAFieldHidingItsParentsThatEqualsIgnores() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), AChildIgnoringItsOwnName.class),
        containsString("field [" + AChildIgnoringItsOwnName.class.getName() + ".name] does not take part in equals()"));
  }

  @Test
  public void reportsHashCodeThrowingOnEqualInstances() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), HashCodeThrows.class),
        containsString("equals() or hashCode() threw java.lang.UnsupportedOperationException: no hash"
            + " comparing two equal instances"));
  }

  @Test
  public void reportsAConstructorRejectingTheEqualCopyAsSuch() {
    AcceptsOnlyTheFirstBoxOfEachValue.reset();
    try {
      assertThat(failureOf(new EqualsAndHashCodeTester(), AcceptsOnlyTheFirstBoxOfEachValue.class),
          containsString("building an equal copy failed: [public " + AcceptsOnlyTheFirstBoxOfEachValue.class.getName()
              + "(java.lang.Long)] threw java.lang.IllegalArgumentException: not the first box"));
    } finally {
      AcceptsOnlyTheFirstBoxOfEachValue.reset();
    }
  }

  @Test
  public void warnsAboutAFieldWhoseVariationTheConstructorRejects() {
    RejectsNewInstancesOnceHashed.reset();
    try {
      List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), RejectsNewInstancesOnceHashed.class);

      LogEvent warning = eventContaining(events, "could not vary field [name]");
      assertThat(warning.getMessage(), containsString("building an instance with another value failed: [public "
          + RejectsNewInstancesOnceHashed.class.getName() + "(java.lang.String)] threw"
          + " java.lang.IllegalStateException: no new instances once hashed"));
    } finally {
      RejectsNewInstancesOnceHashed.reset();
    }
  }

  @Test(timeout = 10000)
  public void namesTheLastCauseOfARejectionWhoseCausesLoop() {
    RejectsWithACyclicCauseOnceHashed.reset();
    try {
      List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(),
          RejectsWithACyclicCauseOnceHashed.class);

      assertThat(eventContaining(events, "could not vary field [name]").getMessage(),
          containsString("building an instance with another value failed: [public "
              + RejectsWithACyclicCauseOnceHashed.class.getName() + "(java.lang.String)] threw"
              + " java.lang.IllegalStateException: first, caused by java.lang.IllegalArgumentException: second"));
    } finally {
      RejectsWithACyclicCauseOnceHashed.reset();
    }
  }

  @Test
  public void passesTheSameArgumentForASkippedNonFinalFieldTheConstructorAssigns() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("data"),
        ASkippedMutableArrayFromTheConstructor.class);
  }

  @Test
  public void leavesTheFieldsOfJdkSuperclassesAlone() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), ALabelledList.class);

    assertThat(eventContaining(events, "takes part in equals()").getMessage(),
        containsString("equals() ignores [label]"));
  }

  /**
   * Timestamp's own field nanos is readable up to JDK 15, where only stopping at the JDK superclass keeps it out.
   */
  @Test
  public void leavesTheFieldsOfASuperclassThePlatformLoaderLoadsAlone() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), ALabelledTimestamp.class);

    String participation = eventContaining(events, "takes part in equals()").getMessage();
    assertThat(participation, containsString("equals() ignores [label]"));
    assertThat(participation, not(containsString("nanos")));
  }

  @Test
  public void reportsEqualsThrowingWhenAFieldDiffersAndGoesOnToTheNextField() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), EqualsThrowsWhenCountDiffers.class,
        "equals() or hashCode() threw java.lang.IllegalStateException: counts differ when field [count] differs");

    assertThat(eventContaining(events, "takes part in equals()").getMessage(), containsString("[name]"));
  }

  @Test
  public void skipsAClassWhoseEqualsAndHashCodeAreAbstract() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester().strict(), AnAbstractEqualityContract.class);
  }

  @Test
  public void failsWhenEqualsComparesABigDecimalFieldWithDoubleEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ComparesABigDecimalWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesABigIntegerFieldWithDoubleEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ComparesABigIntegerWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesACollectionFieldWithDoubleEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ComparesAListWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void failsWhenEqualsComparesADateFieldWithDoubleEquals() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), ComparesADateWithDoubleEquals.class),
        containsString("an instance built from the same constructor arguments and equal field values is not equal"));
  }

  @Test
  public void reportsTheBusinessKeysAsTheFieldsInEquals() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), ABusinessValueWithKeys.class);

    assertThat(eventContaining(events, "takes part in equals()").getMessage(),
        containsString("takes part in equals(): [code, region]; equals() ignores [note]"));
  }

  @Test
  public void givesASkippedBusinessKeyTheSameValueInEveryInstance() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("code"), ABusinessValueWithKeys.class);
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("region"), ABusinessValueWithKeys.class);
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("note").strict(), ABusinessValueWithKeys.class);
  }

  @Test
  public void makesEveryInstanceThroughTheFirstByParameterTypeNameOfTwoConstructorsOfOneLength() {
    AValueWithConstructorsOfOneLength.reset();

    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester(), AValueWithConstructorsOfOneLength.class);

    assertThat(AValueWithConstructorsOfOneLength.madeBy().isEmpty(), equalTo(false));
    assertThat(AValueWithConstructorsOfOneLength.madeBy().contains("(BigDecimal)"), equalTo(false));
  }

  @Test
  public void passesAValueWithACopyConstructorBesideAnotherOfOneLength() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester(), AValueWithACopyConstructor.class);
  }

  @Test
  public void makesEveryInstanceThroughAConstructorThatDoesNotTakeItsOwnClassThoughACopyConstructorIsShorter() {
    AValueWithACopyConstructorShorterThanTheOther.reset();

    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester(),
        AValueWithACopyConstructorShorterThanTheOther.class);

    assertThat(AValueWithACopyConstructorShorterThanTheOther.madeBy().isEmpty(), equalTo(false));
    assertThat(AValueWithACopyConstructorShorterThanTheOther.madeBy().contains("copy"), equalTo(false));
  }

  @Test
  public void namesTheSeedInItsFailures() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualToNull.class), containsString("(random values from "));
  }

  @Test
  public void aConstructorArgumentThatCannotBeMadeIsReportedWithTheClassAndConstructor() {
    final IllegalStateException cannotMakeOne = new IllegalStateException("cannot make a Source");
    Validator validator = ValidatorBuilder.create()
        .with(new EqualsAndHashCodeTester())
        .withRandomGenerator(new RandomGenerator() {
          public Collection<Class<?>> getTypes() {
            return Collections.<Class<?>>singletonList(AConstructorTakingAnUnmakeableSource.Source.class);
          }

          public Object doGenerate(Class<?> type) {
            throw cannotMakeOne;
          }
        })
        .build();

    try {
      validator.validate(PojoClassFactory.getPojoClass(AConstructorTakingAnUnmakeableSource.class));
    } catch (RuntimeException failure) {
      String className = AConstructorTakingAnUnmakeableSource.class.getName();
      assertThat(failure.getMessage(), containsString("[" + className + "]"));
      assertThat(failure.getMessage(), containsString(AConstructorTakingAnUnmakeableSource.Source.class.getName()));
      assertThat(failure.getCause(), sameInstance((Throwable) cannotMakeOne));
      return;
    }
    throw new AssertionError("Expected the generator's failure");
  }

  @Test
  public void namesTheClassInItsFailures() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), EqualToNull.class),
        containsString("[" + EqualToNull.class.getName() + "]"));
  }

  @Test
  public void warnsThatAFieldTheConstructorGeneratesKeepsInstancesApart() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), AGeneratedId.class);

    LogEvent warning = eventContaining(events, "no two instances are equal");
    Assert.assertEquals(LogEvent.Priority.WARN, warning.getPriority());
    assertThat(warning.getMessage(), containsString("the constructor gives field [id] a new value in each instance"));
  }

  @Test
  public void strictlyFailsWhenAFieldTheConstructorGeneratesKeepsInstancesApart() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), AGeneratedId.class),
        containsString("no two instances are equal, so equals() is checked only against the instance itself, null and"
            + " another type: the constructor gives field [id] a new value in each instance"));
  }

  @Test
  public void strictlyFailsWithTheTrueReasonWhenTheConstructorMakesAnObjectWhoseEqualsIsIdentity() {
    String failure = failureOf(new EqualsAndHashCodeTester().strict(), ACountFromAStart.class);
    assertThat(failure, containsString("could not vary field [count], so whether it takes part in equals() is not"
        + " checked: the constructor makes a new [java.util.concurrent.atomic.AtomicLong], whose equals() is"
        + " identity, in each instance"));
    assertThat(failure, not(containsString("does not take part in equals()")));
  }

  @Test
  public void passesWhenTheConstructorMakesAnObjectWhoseEqualsIsIdentity() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester(), ACountFromAStart.class);
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("count").strict(), ACountFromAStart.class);
  }

  @Test
  public void strictlyPassesWhenTheFieldTheConstructorGeneratesIsExempt() {
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("id").strict(), AGeneratedId.class);
  }

  @Test
  public void reportsAFieldTheConstructorGeneratesAsIgnoredWhenInstancesDifferingInItAreEqual() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), ASequenceNumber.class);

    assertThat(eventContaining(events, "takes part in equals()").getMessage(),
        containsString("takes part in equals(): [name]; equals() ignores [number]"));
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), ASequenceNumber.class),
        containsString("field [number] does not take part in equals()"));
    CommonCode.shouldPassTesterValidation(new EqualsAndHashCodeTester("number").strict(), ASequenceNumber.class);
  }

  @Test
  public void failsWhenHashCodeUsesAFieldTheConstructorGeneratesAndEqualsIgnores() {
    assertThat(failureOf(new EqualsAndHashCodeTester(), HashesItsSequenceNumber.class),
        containsString("hashCode() changed with field [number], which equals() ignores"));
  }

  /**
   * AbstractList's hashCode() loops up to size() and its equals() compares get(int), which the generated subclass
   * implements; equals() throws, having called only size(), when the random size is negative.
   */
  @Test(timeout = 60000)
  public void warnsThatTheGeneratedMethodsOfAnAbstractClassKeepInstancesApart() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), AnAbstractList.class);

    LogEvent warning = eventContaining(events, "so equals() is checked only against the instance itself");
    Assert.assertEquals(LogEvent.Priority.WARN, warning.getPriority());
    assertThat(warning.getMessage(), containsString("null and another type: the subclass generated for it implements"
        + " ["));
    assertThat(warning.getMessage(), containsString("size()] with a new random value in each instance"));
  }

  @Test(timeout = 60000)
  public void strictlyFailsWhenTheGeneratedMethodsOfAnAbstractClassKeepInstancesApart() {
    String failure = failureOf(new EqualsAndHashCodeTester().strict(), AnAbstractList.class);

    assertThat(failure, containsString("so equals() is checked only against the instance itself, null and another"
        + " type: the subclass generated for it implements ["));
    assertThat(failure, containsString("size()] with a new random value in each instance"));
  }

  @Test
  public void warnsThatNoTwoInstancesAreEqualWhenEqualsComparesAGeneratedMethod() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), AnAbstractCounter.class);

    assertThat(eventContaining(events, "so equals() is checked only").getMessage(),
        containsString("no two instances are equal, so equals() is checked only against the instance itself, null and"
            + " another type: the subclass generated for it implements [count()] with a new random value in each"
            + " instance"));
  }

  @Test
  public void warnsWithWhatComparingTwoInstancesThrewWhenEqualsComparesAGeneratedMethod() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), ThrowsWhenAbstractCountsDiffer.class);

    assertThat(eventContaining(events, "so equals() is checked only").getMessage(),
        containsString("comparing two instances threw java.lang.IllegalStateException: counts differ, so equals() is"
            + " checked only against the instance itself, null and another type: the subclass generated for it"
            + " implements [count()]"));
  }

  @Test
  public void strictlySaysWhyItCouldNotVaryAFinalNestedBeanWhoseRandomValuesAreAllEqual() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), HoldsAFinalNestedBean.class),
        containsString("could not vary field [address], so whether it takes part in equals() is not checked:"
            + " constructor argument 0 has no second value of its type: none of the 20 random values made for ["
            + AnAddress.class.getName() + "] differed from the argument"));
  }

  @Test
  public void strictlySaysWhyItCouldNotVaryAFinalFieldWhoseEnumHasOneConstant() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), HoldsAFinalSingleConstantEnum.class),
        containsString("could not vary field [kind], so whether it takes part in equals() is not checked: constructor"
            + " argument 0 has no second value of its type: [" + AFieldWithOneValue.OnlyKind.class.getName()
            + "] has one constant"));
  }

  @Test
  public void variesAFieldTheConstructorClampsByTryingArgumentsUntilItDiffers() {
    for (long seed = 0; seed < 10; seed++)
      ValidatorBuilder.create().with(new EqualsAndHashCodeTester().strict()).withSeed(seed).build()
          .validate(PojoClassFactory.getPojoClass(AClampedCount.class));
  }

  @Test
  public void saysNoArgumentTheConstructorTakesChangesAFieldItSetsToAConstant() {
    assertThat(failureOf(new EqualsAndHashCodeTester().strict(), IgnoresItsArgument.class),
        containsString("could not vary field [count], so whether it takes part in equals() is not checked: the 20"
            + " other values tried for constructor argument 0 all left it unchanged"));
  }

  @Test
  public void triesTwentyOtherArgumentsForAFieldTheConstructorStopsVarying() {
    ACountThatStopsVaryingOnceCompared.startVarying();

    new EqualsAndHashCodeTester().run(PojoClassFactory.getPojoClass(ACountThatStopsVaryingOnceCompared.class));

    assertThat(ACountThatStopsVaryingOnceCompared.countOtherArgumentsTriedSinceTheFirstCompare(), equalTo(20));
  }

  @Test
  public void saysWhichOtherFieldChangesWithTheArgumentADerivedFieldComesFrom() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), AFinalFieldWithNoBinding.class);

    assertThat(eventContaining(events, "could not vary field [upper]").getMessage(),
        containsString("changing constructor argument 0 also changes field [name]"));
  }

  @Test
  public void saysTheConstructorTakesNoArgumentOfTheTypeOfADerivedField() {
    List<LogEvent> events = eventsWhileRunning(new EqualsAndHashCodeTester(), DerivesALabelFromANumber.class);

    assertThat(eventContaining(events, "could not vary field [label]").getMessage(),
        containsString("the constructor used, [public " + DerivesALabelFromANumber.class.getName() + "(int)], takes no"
            + " argument of a type that can hold it"));
  }

  private static String failureOf(Tester tester, Class<?> clazz) {
    try {
      tester.run(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError failure) {
      return failure.getMessage();
    }
    throw new AssertionError(tester + " passed " + clazz.getName());
  }

  private static List<LogEvent> eventsWhileRunning(Tester tester, Class<?> clazz) {
    return eventsWhileRunning(tester, clazz, null);
  }

  /**
   * @param expectedFailure
   *     text the run's failure must contain, or null when the run must pass.
   */
  private static List<LogEvent> eventsWhileRunning(Tester tester, Class<?> clazz, String expectedFailure) {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(EqualsAndHashCodeTester.class);
    try {
      if (expectedFailure == null)
        tester.run(PojoClassFactory.getPojoClass(clazz));
      else
        assertThat(failureOf(tester, clazz), containsString(expectedFailure));
      return spyAppender.getEventsForLogger(EqualsAndHashCodeTester.class);
    } finally {
      spyAppender.stopCaptureForLogger(EqualsAndHashCodeTester.class);
      LoggerFactory.autoDetect();
    }
  }

  private static LogEvent eventContaining(List<LogEvent> events, String text) {
    for (LogEvent event : events)
      if (event.getMessage().contains(text))
        return event;
    throw new AssertionError("No log event containing [" + text + "] in " + events);
  }

  @Test
  public void cannotBeExtended() {
    Assert.assertTrue(Modifier.isFinal(EqualsAndHashCodeTester.class.getModifiers()));
  }
}
