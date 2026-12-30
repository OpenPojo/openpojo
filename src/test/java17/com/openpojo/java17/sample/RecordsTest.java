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

package com.openpojo.java17.sample;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Collections;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.bytecode.asm.FieldAccessReader;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SerializableMustHaveSerialVersionUIDRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.GetterTesterNormalisingConstructorTest;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.ToStringTester;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Records (#151): accessors count as getters, components are set only through the canonical constructor.
 */
public class RecordsTest {

  @Test
  public void aRecordsToStringReadsItsComponentsThroughFieldHandles() throws Exception {
    assertThat(FieldAccessReader.reads(ASquare.class.getDeclaredField("side"), "toString", new Class<?>[0]),
        is(true));
  }

  @Test
  public void aRecordsEqualsAndHashCodePassStrictlyWithoutWritingItsFinalFields() {
    new EqualsAndHashCodeTester().strict().run(PojoClassFactory.getPojoClass(ARecord.class));
  }

  @Test
  public void aSkippedRecordComponentKeepsTheSameArgumentInEqualInstances() {
    new EqualsAndHashCodeTester("data").strict().run(PojoClassFactory.getPojoClass(ARecordWithAnArray.class));
    try {
      new EqualsAndHashCodeTester().run(PojoClassFactory.getPojoClass(ARecordWithAnArray.class));
    } catch (AssertionError expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().contains("is not equal to another"));
      return;
    }
    Assert.fail("A record comparing its array by reference passed");
  }

  @Test
  public void aRecordWhoseCompactConstructorReordersItsComponentsPassesGetterTesterOnEverySeed() {
    GetterTesterNormalisingConstructorTest.assertPassesOnEverySeed(ARecordWithANormalisingConstructor.class);
  }

  @Test
  public void aRecordWhoseCompactConstructorRefusesItsArgumentIsReportedWithTheConstructorAndWhatItThrew() {
    String constructor = "[public " + ARecordWithARangeCheck.class.getName() + "(int)] threw"
        + " java.lang.IllegalArgumentException: percent must be 0 to 100, was ";
    for (Tester tester : Arrays.asList(new GetterTester(), new ToStringTester(), new EqualsAndHashCodeTester())) {
      try {
        tester.run(PojoClassFactory.getPojoClass(ARecordWithARangeCheck.class));
        Assert.fail(tester + " should have failed");
      } catch (RuntimeException | AssertionError failure) {
        assertThat(tester.toString(), failure.getMessage(), containsString(constructor));
      }
    }
  }

  @Test
  public void aRecordOfJdkTypesPassesTheGetterTesterWithoutAddOpens() {
    ValidatorBuilder.create().with(new GetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(ARecordOfJdkTypes.class));
  }

  @Test
  public void aSerializableRecordWithoutASerialVersionUIDPassesTheRuleThatAsksForOne() {
    Assert.assertTrue(Serializable.class.isAssignableFrom(ASerializableRecord.class));
    new SerializableMustHaveSerialVersionUIDRule().evaluate(PojoClassFactory.getPojoClass(ASerializableRecord.class));
  }

  @Test
  public void aSerializableRecordIsLeftAloneByThatRuleWhateverFormItsOwnFieldHas() {
    new SerializableMustHaveSerialVersionUIDRule()
        .evaluate(PojoClassFactory.getPojoClass(ASerializableRecordWithAnIntSerialVersionUID.class));
  }

  @Test
  public void pojoClassKnowsARecordAndASealedType() {
    Assert.assertTrue(PojoClassFactory.getPojoClass(ARecord.class).isRecord());
    Assert.assertFalse(PojoClassFactory.getPojoClass(ACircle.class).isRecord());
    Assert.assertTrue(PojoClassFactory.getPojoClass(ASealedShape.class).isSealed());
    Assert.assertFalse(PojoClassFactory.getPojoClass(AnAbstractJava17Pojo.class).isSealed());
  }

  @Test
  public void recordComponentsAreFieldsWithTheirAccessorsAsGetters() {
    PojoClass record = PojoClassFactory.getPojoClass(ARecord.class);
    Assert.assertEquals(2, record.getPojoFields().size());
    for (PojoField field : record.getPojoFields()) {
      Assert.assertTrue(field + " should have a getter", field.hasGetter());
      Assert.assertEquals(field.getName(), field.getGetter().getName());
      Assert.assertFalse(field + " should have no setter", field.hasSetter());
    }
  }

  @Test
  public void anAccessorAJdkInterfaceDeclaresIsStillTheGetterOfARecordComponent() {
    PojoField get = PojoClassFactory.getPojoClass(ARecordThatIsASupplier.class).getPojoFields().get(0);
    Assert.assertEquals("get", get.getGetter().getName());
    ValidatorBuilder.create().with(new GetterMustExistRule()).with(new GetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(ARecordThatIsASupplier.class));
  }

  @Test
  public void aRecordAccessorThatNeverReadsItsComponentIsStillItsGetterAndFailsWithoutAHint() {
    for (boolean checkedByBytecode : new boolean[] { false, true }) {
      ValidatorBuilder builder = ValidatorBuilder.create().with(new GetterMustExistRule()).with(new GetterTester());
      if (checkedByBytecode)
        builder.withAccessorsCheckedByBytecode();
      try {
        builder.build().validate(PojoClassFactory.getPojoClass(ARecordWhoseAccessorIgnoresItsComponent.class));
      } catch (AssertionError expected) {
        assertThat(expected.getMessage(), containsString("Getter returned non equal value"));
        assertThat(expected.getMessage(), not(containsString("missing a getter")));
        assertThat(expected.getMessage(), not(containsString("withAccessorsCheckedByBytecode")));
        assertThat(expected.getMessage(), not(containsString("is named after the field")));
        continue;
      }
      Assert.fail("A record accessor that ignores its component passed, checked by bytecode: " + checkedByBytecode);
    }
  }

  @Test
  public void aWitherIsNotTheSetterOfARecordComponent() {
    for (PojoField field : PojoClassFactory.getPojoClass(ARecordWithAWither.class).getPojoFields())
      Assert.assertFalse(field + " should have no setter", field.hasSetter());
  }

  @Test
  public void aComponentsAccessorBeatsAPrefixedGetterAndAPrefixedWitherIsTested() {
    final StringBuilder accessors = new StringBuilder();
    ValidatorBuilder.create()
        .withGetterPrefix("has")
        .withSetterPrefix("with")
        .with(new GetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .with(new Tester() {
          public void run(PojoClass pojoClass) {
            for (PojoField field : pojoClass.getPojoFields())
              accessors.append(field.getName()).append('=').append(field.getGetter().getName()).append('/')
                  .append(field.hasSetter() ? field.getSetter().getName() : null).append(' ');
          }
        })
        .build()
        .validate(PojoClassFactory.getPojoClass(ARecordWithPrefixedMethods.class));

    Assert.assertEquals("ready=ready/null count=count/withCount ", accessors.toString());
  }

  @Test
  public void validatesARecordWithTheValidatorFromIssue151() {
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new SetterMustExistRule())
        .with(new SetterTester())
        .with(new GetterTester())
        .with(new ToStringTester())
        .build();
    validator.validate(PojoClassFactory.getPojoClass(ARecordWithAList.class));
    validator.validate(PojoClassFactory.getPojoClass(ARecord.class));
    validator.validate(PojoClassFactory.getPojoClass(ASquare.class));
    validator.validate(PojoClassFactory.getPojoClass(ARecordWithAWither.class));
  }

  @Test
  public void failsARecordWhoseToStringHidesAComponent() {
    Validator validator = ValidatorBuilder.create().with(new ToStringTester()).build();
    try {
      validator.validate(PojoClassFactory.getPojoClass(ARecordWithABrokenToString.class));
    } catch (AssertionError expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().contains("secret="));
      return;
    }
    Assert.fail("ToStringTester should fail a record whose toString hides a component");
  }

  @Test
  public void passesAGeneratedToStringWhenAnAccessorReturnsACopy() {
    ValidatorBuilder.create().with(new ToStringTester()).build()
        .validate(PojoClassFactory.getPojoClass(ARecordWithADefensiveCopy.class));
  }

  @Test
  public void failsAHiddenComponentWhoseNameEndsAnotherComponentName() {
    Validator validator = ValidatorBuilder.create().with(new ToStringTester()).build();
    for (int run = 0; run < 20; run++) {
      try {
        validator.validate(PojoClassFactory.getPojoClass(ARecordHidingAPrefixedComponent.class));
      } catch (AssertionError expected) {
        Assert.assertTrue(expected.getMessage(), expected.getMessage().contains("active="));
        continue;
      }
      Assert.fail("Run " + run + ": ToStringTester should fail a record whose toString hides active");
    }
  }

  @Test
  public void failsARecordToStringOutsideTheRecordForm() {
    Validator validator = ValidatorBuilder.create().with(new ToStringTester()).build();
    try {
      validator.validate(PojoClassFactory.getPojoClass(AnEmptyRecordWithAnyToString.class));
    } catch (AssertionError expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().contains("AnEmptyRecordWithAnyToString["));
      return;
    }
    Assert.fail("ToStringTester should fail a record whose toString is not Name[...]");
  }

  @Test
  public void writingARecordsFieldFailsAndNamesNoFlag() {
    PojoField name = null;
    for (PojoField field : PojoClassFactory.getPojoClass(ARecord.class).getPojoFields())
      if (field.getName().equals("name"))
        name = field;
    SpyAppender spyAppender = new SpyAppender();
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    spyAppender.startCaptureForLogger(PojoField.class);
    try {
      name.set(new ARecord("a", 1), "b");
    } catch (ReflectionException refused) {
      Assert.assertEquals("Cannot write [private final java.lang.String " + ARecord.class.getName() + ".name]: no JDK"
          + " allows writing a record's field through reflection.", refused.getMessage());
      Assert.assertEquals(Collections.<LogEvent>emptyList(), spyAppender.getEventsForLogger(PojoField.class));
      return;
    } finally {
      spyAppender.stopCaptureForLogger(PojoField.class);
      LoggerFactory.autoDetect();
    }
    Assert.fail("A record's field was written");
  }

  @Test
  public void generatesARandomRecord() {
    ARecord first = RandomFactory.getRandomValue(ARecord.class);
    Assert.assertNotNull(first);
    Assert.assertNotNull(first.name());

    boolean varied = false;
    for (int attempt = 0; attempt < 10 && !varied; attempt++)
      varied = !first.equals(RandomFactory.getRandomValue(ARecord.class));
    Assert.assertTrue(varied);
  }
}
