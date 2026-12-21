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
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.cache.PojoCache;
import com.openpojo.reflection.internal.impl.PojoMethodFactory;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.configuration.sample.accessorprefixes.AFetchGetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.AFetchGetterOfAnotherField;
import com.openpojo.validation.configuration.sample.accessorprefixes.AFetchQueryAndAGetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.AFinalFieldWithAWithThatDropsIt;
import com.openpojo.validation.configuration.sample.accessorprefixes.AFluentWithSetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.AGetterBothPrefixedAndNamedAfterTheField;
import com.openpojo.validation.configuration.sample.accessorprefixes.AHasGetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.AHasQueryOfAList;
import com.openpojo.validation.configuration.sample.accessorprefixes.ALombokStyleHasGetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.APrefixedFieldWithAFluentSetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.APrefixedFieldWithAHasGetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.ASetterAndAFluentWither;
import com.openpojo.validation.configuration.sample.accessorprefixes.ASetterBothPrefixedAndNamedAfterTheField;
import com.openpojo.validation.configuration.sample.accessorprefixes.AStaticFieldAndAStaticFactory;
import com.openpojo.validation.configuration.sample.accessorprefixes.AStaticFieldWithInstancePrefixedAccessors;
import com.openpojo.validation.configuration.sample.accessorprefixes.AStaticWithFactoryAndASetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.AWithThatNeverWritesAndABareSetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.AWithThatNeverWritesAndASetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.AWitherThatDropsTheValue;
import com.openpojo.validation.configuration.sample.accessorprefixes.AnAbstractGetAndAnIs;
import com.openpojo.validation.configuration.sample.accessorprefixes.AnAbstractHasAndAnIs;
import com.openpojo.validation.configuration.sample.accessorprefixes.AnAbstractWitherAndASetter;
import com.openpojo.validation.configuration.sample.accessorprefixes.LombokWithers;
import com.openpojo.validation.configuration.sample.accessorprefixes.ThreeGettersOfOneFlag;
import com.openpojo.validation.internal.DefaultValidator;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * ValidatorBuilder.withGetterPrefix and withSetterPrefix (#60, #122, #54).
 */
public class AccessorPrefixesTest {

  @Test
  public void aGetterPrefixMakesHasExtensionsTheGetterOfExtensions() {
    accessorRulesAndTesters().withGetterPrefix("has").build().validate(PojoClassFactory.getPojoClass(AHasGetter.class));

    assertFailsWith(ValidatorBuilder.create().with(new GetterMustExistRule()), AHasGetter.class,
        "is missing a getter");
  }

  @Test
  public void aGetterPrefixIsForFieldsOfAnyType() {
    accessorRulesAndTesters().withGetterPrefix("fetch").build()
        .validate(PojoClassFactory.getPojoClass(AFetchGetter.class));
  }

  @Test
  public void aGetterFoundThroughAPrefixIsTestedAndHintedAsAPrefixedGetter() {
    try {
      ValidatorBuilder.create().with(new GetterTester()).withGetterPrefix("fetch").build()
          .validate(PojoClassFactory.getPojoClass(AFetchGetterOfAnotherField.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("Getter returned non equal value for field"));
      assertThat(expected.getMessage(), containsString("If [fetchName()] is not the getter of field [name]"));
      return;
    }
    Assert.fail("fetchName() returns nickname, so GetterTester should fail it");
  }

  @Test
  public void aGetterNamedBothWithAPrefixAndAfterTheFieldIsHintedAsAPrefixedGetter() {
    String namedAfterTheField = "[hasName()] is named after the field";

    assertThat(getterFailure(ValidatorBuilder.create()), containsString(namedAfterTheField));
    String prefixed = getterFailure(ValidatorBuilder.create().withFieldPrefix("has").withGetterPrefix("has"));
    assertThat(prefixed, containsString("If [hasName()] is not the getter of field [hasName]"));
    assertThat(prefixed, not(containsString(namedAfterTheField)));
  }

  @Test
  public void aGetterFoundThroughAPrefixMustReturnTheFieldsType() {
    assertFailsWith(ValidatorBuilder.create().with(new GetterMustExistRule()).withGetterPrefix("has"),
        AHasQueryOfAList.class, "is missing a getter");
  }

  @Test
  public void aGetterPrefixIsTriedBeforeGetAndIs() {
    Assert.assertEquals("isActive", getterOf(ValidatorBuilder.create(), ThreeGettersOfOneFlag.class, "active"));
    Assert.assertEquals("hasActive",
        getterOf(ValidatorBuilder.create().withGetterPrefix("has"), ThreeGettersOfOneFlag.class, "active"));
  }

  @Test
  public void getterPrefixesAreTriedInTheOrderTheyWereAdded() {
    Assert.assertEquals("fetchActive", getterOf(ValidatorBuilder.create().withGetterPrefix("fetch")
        .withGetterPrefix("has"), ThreeGettersOfOneFlag.class, "active"));
    Assert.assertEquals("hasActive", getterOf(ValidatorBuilder.create().withGetterPrefix("has")
        .withGetterPrefix("fetch"), ThreeGettersOfOneFlag.class, "active"));
  }

  @Test
  public void aGetterPrefixFindsLombokNames() {
    Assert.assertEquals("hasAFlag",
        getterOf(ValidatorBuilder.create().withGetterPrefix("has"), ALombokStyleHasGetter.class, "aFlag"));
    accessorRulesAndTesters().withGetterPrefix("has").build()
        .validate(PojoClassFactory.getPojoClass(ALombokStyleHasGetter.class));
  }

  @Test
  public void aSetterPrefixMakesAFluentWithNameTheSetterOfName() {
    accessorRulesAndTesters().withSetterPrefix("with").build()
        .validate(PojoClassFactory.getPojoClass(AFluentWithSetter.class));

    assertFailsWith(ValidatorBuilder.create().with(new SetterMustExistRule()), AFluentWithSetter.class,
        "is missing a setter");
  }

  @Test
  public void aSetterNamedBothWithAPrefixAndAfterTheFieldIsHintedAsAPrefixedSetter() {
    String namedAfterTheField = "[withName(..)] is named after the field";

    assertThat(setterFailure(ValidatorBuilder.create()), containsString(namedAfterTheField));
    String prefixed = setterFailure(ValidatorBuilder.create().withFieldPrefix("with").withSetterPrefix("with"));
    assertThat(prefixed, containsString("If [withName(..)] is not the setter of field [withName]"));
    assertThat(prefixed, not(containsString(namedAfterTheField)));
  }

  @Test
  public void aStaticMethodNamedWithAPrefixIsNotTheAccessorOfAnInstanceField() {
    Assert.assertEquals("setName", setterOf(withers(), AStaticWithFactoryAndASetter.class, "name"));
    Assert.assertEquals("getName",
        getterOf(ValidatorBuilder.create().withGetterPrefix("fetch"), AStaticWithFactoryAndASetter.class, "name"));
  }

  @Test
  public void anInstanceMethodNamedWithAPrefixIsNotTheAccessorOfAStaticField() {
    Assert.assertNull(getterOf(ValidatorBuilder.create().withGetterPrefix("fetch"),
        AStaticFieldWithInstancePrefixedAccessors.class, "name"));
    Assert.assertNull(setterOf(withers(), AStaticFieldWithInstancePrefixedAccessors.class, "name"));
  }

  @Test
  public void aStaticFactoryNamedWithASetterPrefixIsNotTheSetterOfAStaticField() {
    Assert.assertNull(setterOf(withers(), AStaticFieldAndAStaticFactory.class, "greeting"));
    ValidatorBuilder.create().with(new SetterTester()).withSetterPrefix("with").build()
        .validate(PojoClassFactory.getPojoClass(AStaticFieldAndAStaticFactory.class));
  }

  @Test
  public void anAbstractMethodNamedWithAPrefixIsPassedOverForTheNextName() {
    Assert.assertEquals("setName", setterOf(withers(), AnAbstractWitherAndASetter.class, "name"));
    Assert.assertEquals("isActive",
        getterOf(ValidatorBuilder.create().withGetterPrefix("has"), AnAbstractHasAndAnIs.class, "active"));
  }

  @Test
  public void aPrefixThatMakesAStandardNameKeepsItsStandardTreatment() {
    Assert.assertNull(getterOf(ValidatorBuilder.create(), AnAbstractGetAndAnIs.class, "active"));
    Assert.assertNull(
        getterOf(ValidatorBuilder.create().withGetterPrefix("get"), AnAbstractGetAndAnIs.class, "active"));
  }

  @Test
  public void aSetterPrefixIsTriedBeforeSet() {
    Assert.assertEquals("setName", setterOf(ValidatorBuilder.create(), ASetterAndAFluentWither.class, "name"));
    Assert.assertEquals("withName",
        setterOf(ValidatorBuilder.create().withSetterPrefix("with"), ASetterAndAFluentWither.class, "name"));
  }

  @Test
  public void lombokWithersOfFinalFieldsAreTheirSettersAndPassAsWithers() {
    Assert.assertEquals("withName", setterOf(withers(), LombokWithers.class, "name"));
    Assert.assertEquals("withCount", setterOf(withers(), LombokWithers.class, "count"));
    Assert.assertEquals("withActive", setterOf(withers(), LombokWithers.class, "isActive"));
    Assert.assertEquals("withAField", setterOf(withers(), LombokWithers.class, "aField"));

    accessorRulesAndTesters().withSetterPrefix("with").build()
        .validate(PojoClassFactory.getPojoClass(LombokWithers.class));
  }

  @Test
  public void aWitherFoundThroughAPrefixIsTested() {
    ValidatorBuilder.create().with(new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(AWitherThatDropsTheValue.class));

    assertFailsWith(ValidatorBuilder.create().with(new SetterTester()).withSetterPrefix("with"),
        AWitherThatDropsTheValue.class, "Wither test failed, non equal value on the instance it returned");
  }

  @Test
  public void theHintForAFinalFieldsSetterSaysNoRuleReportsItMissing() {
    try {
      withers().with(new SetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(AFinalFieldWithAWithThatDropsIt.class));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("If [withName(..)] is not the setter of field [name]"));
      assertThat(expected.getMessage(), containsString("leaves the field without one, which no rule reports for a"
          + " final field"));
      assertThat(expected.getMessage(), not(containsString("which only SetterMustExistRule reports")));
      return;
    }
    Assert.fail("withName(..) drops its value, so SetterTester should fail it");
  }

  @Test
  public void aSetterPrefixIsAddedToTheNameWithoutTheFieldPrefix() {
    accessorRulesAndTesters().withFieldPrefix("m").withSetterPrefix("with").build()
        .validate(PojoClassFactory.getPojoClass(APrefixedFieldWithAFluentSetter.class));
  }

  @Test
  public void aPrefixedGetterThatNeverReadsTheFieldIsPassedOverWhenAccessorsAreCheckedByBytecode() {
    Assert.assertEquals("fetchSize",
        getterOf(ValidatorBuilder.create().withGetterPrefix("fetch"), AFetchQueryAndAGetter.class, "size"));
    Assert.assertEquals("getSize", getterOf(ValidatorBuilder.create().withGetterPrefix("fetch")
        .withAccessorsCheckedByBytecode(), AFetchQueryAndAGetter.class, "size"));
  }

  @Test
  public void aGetterPrefixIsAddedToTheNameWithoutTheFieldPrefix() {
    Assert.assertEquals("hasActive", getterOf(ValidatorBuilder.create().withFieldPrefix("m").withGetterPrefix("has"),
        APrefixedFieldWithAHasGetter.class, "mActive"));
    accessorRulesAndTesters().withFieldPrefix("m").withGetterPrefix("has").build()
        .validate(PojoClassFactory.getPojoClass(APrefixedFieldWithAHasGetter.class));
  }

  @Test
  public void aPrefixedSetterThatNeverWritesTheFieldIsPassedOverWhenAccessorsAreCheckedByBytecode() {
    Assert.assertEquals("withName",
        setterOf(withers(), AWithThatNeverWritesAndASetter.class, "name"));
    Assert.assertEquals("setName",
        setterOf(withers().withAccessorsCheckedByBytecode(), AWithThatNeverWritesAndASetter.class, "name"));
  }

  @Test
  public void aBareNameSetterThatFailsNamesThePrefixedSetterPassedOverByBytecode() {
    assertFailsWith(ValidatorBuilder.create().with(new SetterTester()).withSetterPrefix("with")
            .withAccessorsCheckedByBytecode(), AWithThatNeverWritesAndABareSetter.class,
        "[withName(..)] was passed over: it never writes the field");
  }

  @Test
  public void aRejectedPrefixedGetterWarnsAsARejectedGetXDoes() {
    Assert.assertEquals(LogEvent.Priority.WARN, priorityOfRejection(new Runnable() {
      public void run() {
        getterOf(ValidatorBuilder.create().withGetterPrefix("has"), AHasQueryOfAList.class, "items");
      }
    }, "Getter=[hasItems] in class=[" + AHasQueryOfAList.class.getName() + "] rejected"));
  }

  @Test
  public void aStaticMethodNamedWithAPrefixIsRejectedAtDebugAsAStaticBareNameIs() {
    Assert.assertEquals(LogEvent.Priority.DEBUG, priorityOfRejection(new Runnable() {
      public void run() {
        setterOf(withers(), AStaticWithFactoryAndASetter.class, "name");
      }
    }, "Setter=[withName] in class=[" + AStaticWithFactoryAndASetter.class.getName() + "] rejected"));
  }

  @Test
  public void aValidatorsAccessorPrefixesStayWithIt() {
    accessorRulesAndTesters().withGetterPrefix("has").withSetterPrefix("with").build()
        .validate(PojoClassFactory.getPojoClass(AHasGetter.class));

    Assert.assertFalse(field(PojoClassFactory.getPojoClass(AHasGetter.class), "extensions").hasGetter());
    Assert.assertFalse(field(PojoClassFactory.getPojoClass(AFluentWithSetter.class), "name").hasSetter());
    assertFailsWith(ValidatorBuilder.create().with(new GetterMustExistRule()), AHasGetter.class,
        "is missing a getter");
  }

  @Test
  public void validatorsShareTheirPojoClassesOnlyWithTheSameAccessorPrefixes() {
    PojoClass has = pojoClassBuiltBy(ValidatorBuilder.create().withGetterPrefix("has"));

    Assert.assertSame(has, pojoClassBuiltBy(ValidatorBuilder.create().withGetterPrefix("has")));
    Assert.assertTrue(field(has, "extensions").hasGetter());
    Assert.assertNotSame(has, pojoClassBuiltBy(ValidatorBuilder.create().withSetterPrefix("has")));
    Assert.assertNotSame(has, pojoClassBuiltBy(ValidatorBuilder.create().withFieldPrefix("has")));
    Assert.assertNotSame(has, pojoClassBuiltBy(ValidatorBuilder.create().withGetterPrefix("has")
        .withGetterPrefix("fetch")));
    Assert.assertNotSame(pojoClassBuiltBy(ValidatorBuilder.create().withGetterPrefix("has").withGetterPrefix("fetch")),
        pojoClassBuiltBy(ValidatorBuilder.create().withGetterPrefix("fetch").withGetterPrefix("has")));
    Assert.assertNotSame(pojoClassBuiltBy(ValidatorBuilder.create().withSetterPrefix("with")),
        pojoClassBuiltBy(ValidatorBuilder.create().withSetterPrefix("with").withSetterPrefix("but")));
  }

  @Test
  public void aNullOrEmptyAccessorPrefixIsIgnored() {
    Assert.assertTrue(ValidatorBuilder.create().with(new GetterMustExistRule())
        .withGetterPrefix(null).withGetterPrefix("").withSetterPrefix(null).withSetterPrefix("")
        .build() instanceof DefaultValidator);
  }

  private static ValidatorBuilder accessorRulesAndTesters() {
    return ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester());
  }

  /**
   * The level the first log event starting with the text is logged at, while PojoClasses are built afresh.
   */
  private static LogEvent.Priority priorityOfRejection(Runnable building, String start) {
    PojoCache.clear();
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(PojoMethodFactory.class);
    try {
      building.run();
      for (LogEvent event : spyAppender.getEventsForLogger(PojoMethodFactory.class))
        if (event.getMessage().startsWith(start))
          return event.getPriority();
      throw new AssertionError("No log event for " + start);
    } finally {
      spyAppender.stopCaptureForLogger(PojoMethodFactory.class);
    }
  }

  private static String getterFailure(ValidatorBuilder builder) {
    try {
      builder.with(new GetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(AGetterBothPrefixedAndNamedAfterTheField.class));
    } catch (AssertionError expected) {
      return expected.getMessage();
    }
    throw new AssertionError("hasName() returns other, so GetterTester should fail it");
  }

  private static String setterFailure(ValidatorBuilder builder) {
    try {
      builder.with(new SetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(ASetterBothPrefixedAndNamedAfterTheField.class));
    } catch (AssertionError expected) {
      return expected.getMessage();
    }
    throw new AssertionError("withName(..) drops its value, so SetterTester should fail it");
  }

  private static ValidatorBuilder withers() {
    return ValidatorBuilder.create().withSetterPrefix("with");
  }

  private static void assertFailsWith(ValidatorBuilder builder, Class<?> clazz, String message) {
    try {
      builder.build().validate(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString(message));
      return;
    }
    Assert.fail("Validating " + clazz.getSimpleName() + " should have failed with: " + message);
  }

  private static String getterOf(ValidatorBuilder builder, Class<?> clazz, String fieldName) {
    return nameOf(field(pojoClassBuiltBy(builder, clazz), fieldName).getGetter());
  }

  private static String setterOf(ValidatorBuilder builder, Class<?> clazz, String fieldName) {
    return nameOf(field(pojoClassBuiltBy(builder, clazz), fieldName).getSetter());
  }

  private static String nameOf(PojoMethod accessor) {
    return accessor == null ? null : accessor.getName();
  }

  private static PojoField field(PojoClass pojoClass, String name) {
    for (PojoField pojoField : pojoClass.getPojoFields())
      if (pojoField.getName().equals(name))
        return pojoField;
    throw new AssertionError(pojoClass.getName() + " has no field " + name);
  }

  private static PojoClass pojoClassBuiltBy(ValidatorBuilder builder) {
    return pojoClassBuiltBy(builder, AHasGetter.class);
  }

  /**
   * The PojoClass a validator built with the builder gets for the class.
   */
  private static PojoClass pojoClassBuiltBy(ValidatorBuilder builder, final Class<?> clazz) {
    final List<PojoClass> built = new ArrayList<PojoClass>();
    builder.with(new Tester() {
      public void run(PojoClass pojoClass) {
        built.add(PojoClassFactory.getPojoClass(clazz));
      }
    }).build().validate(PojoClassFactory.getPojoClass(clazz));
    return built.get(0);
  }
}
