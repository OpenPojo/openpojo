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

package com.openpojo.reflection.impl;

import java.util.Collections;
import java.util.List;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.cache.PojoCache;
import com.openpojo.reflection.impl.sample.barename.AcronymBareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.BareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.BareNameAccessorsThroughAnonymousClasses;
import com.openpojo.reflection.impl.sample.barename.BareNameAccessorsThroughHelpers;
import com.openpojo.reflection.impl.sample.barename.BareNameAccessorsThroughMethodReferences;
import com.openpojo.reflection.impl.sample.barename.CapitalizedFieldBareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.FluentBareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.GetAndBareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.ImmutableWithAWither;
import com.openpojo.reflection.impl.sample.barename.MutableWithAWither;
import com.openpojo.reflection.impl.sample.barename.NonPublicBareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.PrefixedBareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.WrongTypedGetterAndBareName;
import com.openpojo.reflection.impl.sample.barename.broken.AbstractAccessors;
import com.openpojo.reflection.impl.sample.barename.broken.BareNameGetterReturnsWrongValue;
import com.openpojo.reflection.impl.sample.barename.broken.BareNameQueryIsNotASetter;
import com.openpojo.reflection.impl.sample.barename.broken.BareNameSetterAssignsItsParameter;
import com.openpojo.reflection.impl.sample.barename.broken.BareNameSetterIgnoresValue;
import com.openpojo.reflection.impl.sample.barename.broken.GettersOfAnotherType;
import com.openpojo.reflection.impl.sample.barename.broken.JavaBeansIsNames;
import com.openpojo.reflection.impl.sample.barename.broken.StaticFactoriesNamedAfterFields;
import com.openpojo.reflection.impl.sample.barename.broken.StaticFieldsAndBareNames;
import com.openpojo.reflection.impl.sample.barename.notaccessors.CachedHashCode;
import com.openpojo.reflection.impl.sample.barename.notaccessors.FixedSizeCollection;
import com.openpojo.reflection.impl.sample.barename.notaccessors.ItemsWithASizeField;
import com.openpojo.reflection.impl.sample.barename.notaccessors.LinkedIterator;
import com.openpojo.reflection.impl.sample.barename.notaccessors.PrivateBareNameHelpers;
import com.openpojo.reflection.impl.sample.barename.supertype.FluentBareNameSetterOfAnInterface;
import com.openpojo.reflection.impl.sample.barename.supertype.FluentBareNameSetterReturningObject;
import com.openpojo.reflection.utils.AttributeHelper;
import com.openpojo.registry.ScopedConfiguration;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import com.openpojo.validation.CommonCode;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.sampleclasses.Bad_AGetterAndSetterClass;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

/**
 * A method named after the field is its getter (no parameters) or setter (one parameter of the field's type), after
 * the get/is/set names.
 */
public class PojoFieldBareNameAccessorsTest {

  @Before
  @After
  public void cleanup() {
    PojoCache.clear();
    AttributeHelper.clearRegistry();
  }

  @Test
  public void shouldFindBareNameGetterAndSetter() {
    PojoField name = field(BareNameAccessors.class, "name");

    assertThat(name.getGetter().getName(), is("name"));
    assertThat(name.getSetter().getName(), is("name"));
  }

  @Test
  public void shouldFindBareNameAccessorsOfABoolean() {
    PojoField active = field(BareNameAccessors.class, "active");

    assertThat(active.getGetter().getName(), is("active"));
    assertThat(active.getSetter().getName(), is("active"));
  }

  @Test
  public void shouldFindFluentBareNameSetter() {
    assertThat(field(FluentBareNameAccessors.class, "name").getSetter().getName(), is("name"));
  }

  @Test
  public void shouldFindBareNameAccessorsWithoutTheFieldPrefix() {
    AttributeHelper.registerFieldPrefix("m");
    PojoField name = field(PrefixedBareNameAccessors.class, "mName");

    assertThat(name.getGetter().getName(), is("name"));
    assertThat(name.getSetter().getName(), is("name"));
  }

  @Test
  public void shouldKeepAnAcronymWhenStrippingTheFieldPrefix() {
    AttributeHelper.registerFieldPrefix("m");
    PojoField url = field(AcronymBareNameAccessors.class, "mURL");

    assertThat(url.getGetter().getName(), is("URL"));
    assertThat(url.getSetter().getName(), is("URL"));
  }

  @Test
  public void shouldFindLowerCaseBareNameAccessorsOfACapitalizedField() {
    PojoField name = field(CapitalizedFieldBareNameAccessors.class, "Name");

    assertThat(name.getGetter().getName(), is("name"));
    assertThat(name.getSetter().getName(), is("name"));
  }

  @Test
  public void shouldFindBareNameAccessorsThatReadTheFieldThroughALambdaOrAHelperUnderTheBytecodeCheck() {
    for (String fieldName : new String[] { "name", "label" }) {
      PojoField pojoField = fieldCheckedByBytecode(BareNameAccessorsThroughHelpers.class, fieldName);

      assertThat(fieldName, pojoField.getGetter().getName(), is(fieldName));
      assertThat(fieldName, pojoField.getSetter().getName(), is(fieldName));
    }
  }

  @Test
  public void shouldFindBareNameAccessorsThatReadTheFieldThroughANestedClassUnderTheBytecodeCheck() {
    for (Class<?> clazz : new Class<?>[] { BareNameAccessorsThroughAnonymousClasses.class,
        BareNameAccessorsThroughMethodReferences.class }) {
      PojoField name = fieldCheckedByBytecode(clazz, "name");

      assertThat(clazz.getName(), name.getGetter().getName(), is("name"));
      assertThat(clazz.getName(), name.getSetter().getName(), is("name"));
    }
  }

  @Test
  public void shouldFindPackagePrivateAndProtectedBareNameAccessors() {
    PojoField name = field(NonPublicBareNameAccessors.class, "name");

    assertThat(name.getGetter().getName(), is("name"));
    assertThat(name.getSetter().getName(), is("name"));
  }

  @Test
  public void shouldNotTakeAPrivateMethodNamedAfterTheFieldAsItsAccessor() {
    PojoField name = field(PrivateBareNameHelpers.class, "name");

    assertThat(name.hasGetter(), is(false));
    assertThat(name.hasSetter(), is(false));
    CommonCode.shouldFailRuleValidation(new GetterMustExistRule(), PrivateBareNameHelpers.class);
    CommonCode.shouldFailRuleValidation(new SetterMustExistRule(), PrivateBareNameHelpers.class);
  }

  @Test
  public void shouldNotTakeAMethodAJdkTypeDeclaresAsAnAccessor() {
    assertThat(field(LinkedIterator.class, "next").hasGetter(), is(false));
    assertThat(field(FixedSizeCollection.class, "size").hasGetter(), is(false));
    assertThat(field(CachedHashCode.class, "hashCode").hasGetter(), is(false));

    ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(LinkedIterator.class));
  }

  @Test
  public void shouldTakeAMethodNamedAfterTheFieldThatNeverReadsItAsItsGetterByDefault() {
    assertThat(field(ItemsWithASizeField.class, "size").getGetter().getName(), is("size"));

    CommonCode.shouldFailTesterValidation(new GetterTester(), ItemsWithASizeField.class);
  }

  @Test
  public void aBareNameGetterThatFailsPointsToGetXAndTheBytecodeCheck() {
    String message = getterTesterFailure(ItemsWithASizeField.class);

    assertThat(message, containsString("[size()] is named after the field"));
    assertThat(message, containsString("getSize()"));
    assertThat(message, containsString("ValidatorBuilder.withBareNamesCheckedByBytecode()"));
  }

  @Test
  public void underTheBytecodeCheckAFailingBareNameGetterPointsToGetXOnly() {
    try {
      ValidatorBuilder.create().withBareNamesCheckedByBytecode().with(new GetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(BareNameGetterReturnsWrongValue.class));
    } catch (AssertionError failure) {
      assertThat(failure.getMessage(), containsString("is named after the field and reads it"));
      assertThat(failure.getMessage(), not(containsString("withBareNamesCheckedByBytecode")));
      return;
    }
    Assert.fail(BareNameGetterReturnsWrongValue.class + " passed GetterTester");
  }

  @Test
  public void aGetXThatFailsDoesNotPointToTheBytecodeCheck() {
    assertThat(getterTesterFailure(Bad_AGetterAndSetterClass.class),
        not(containsString("withBareNamesCheckedByBytecode")));
  }

  @Test
  public void shouldNotTakeAMethodNamedAfterTheFieldThatNeverReadsItAsItsGetterUnderTheBytecodeCheck() {
    assertThat(fieldCheckedByBytecode(ItemsWithASizeField.class, "size").hasGetter(), is(false));
    assertThat(field(ItemsWithASizeField.class, "size").hasGetter(), is(true));

    ValidatorBuilder.create().withBareNamesCheckedByBytecode().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(ItemsWithASizeField.class));
  }

  @Test
  public void shouldTestAWitherOfAFieldThatIsNotFinalOnTheInstanceItReturns() {
    PojoField name = field(MutableWithAWither.class, "name");

    assertThat(name.getGetter().getName(), is("name"));
    assertThat(name.getSetter().getName(), is("name"));
    ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build()
        .validate(PojoClassFactory.getPojoClass(MutableWithAWither.class));
  }

  @Test
  public void shouldNotTakeAStaticFactoryNamedAfterAnInstanceFieldAsItsAccessor() {
    assertThat(field(StaticFactoriesNamedAfterFields.class, "defaults").hasGetter(), is(false));
    assertThat(field(StaticFactoriesNamedAfterFields.class, "label").hasSetter(), is(false));
  }

  @Test
  public void shouldTakeStaticBareNameAccessorsOfAStaticField() {
    PojoField count = field(StaticFieldsAndBareNames.class, "count");

    assertThat(count.getGetter().getName(), is("count"));
    assertThat(count.getSetter().getName(), is("count"));
  }

  @Test
  public void shouldNotTakeInstanceMethodsNamedAfterAStaticFieldAsItsAccessors() {
    PojoField total = field(StaticFieldsAndBareNames.class, "total");

    assertThat(total.hasGetter(), is(false));
    assertThat(total.hasSetter(), is(false));
  }

  @Test
  public void shouldKeepTheJavaBeansRuleForABooleanNamedIsX() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(PojoMethodFactory.class);
    try {
      assertThat(field(JavaBeansIsNames.class, "isActive").getGetter().getName(), is("isActive"));
      assertThat(field(JavaBeansIsNames.class, "isOpen").hasGetter(), is(false));

      List<LogEvent> events = spyAppender.getEventsForLogger(PojoMethodFactory.class);
      assertThat(priorityOfRejection(events, "Getter=[isOpen]"), is(LogEvent.Priority.WARN));
      assertThat(rejectionsOf(events, "Getter=[isOpen]"), is(1));
    } finally {
      spyAppender.stopCaptureForLogger(PojoMethodFactory.class);
    }
  }

  @Test
  public void shouldFallBackToBareNameGetterWhenGetXReturnsAnotherType() {
    assertThat(field(WrongTypedGetterAndBareName.class, "tags").getGetter().getName(), is("tags"));
  }

  @Test
  public void shouldCopyThroughBareNameAccessors() {
    BareNameAccessors from = new BareNameAccessors();
    from.name("copied");
    from.active(true);
    BareNameAccessors to = new BareNameAccessors();

    PojoClassFactory.getPojoClass(BareNameAccessors.class).copy(from, to);

    assertThat(to.name(), is("copied"));
    assertThat(to.active(), is(true));
  }

  @Test
  public void shouldTakeAFluentBareNameSetterThatReturnsASupertype() {
    for (Class<?> clazz : new Class<?>[] { FluentBareNameSetterOfAnInterface.class,
        FluentBareNameSetterReturningObject.class }) {
      assertThat(clazz.getName(), field(clazz, "name").getSetter().getName(), is("name"));
      ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build()
          .validate(PojoClassFactory.getPojoClass(clazz));
    }
  }

  @Test
  public void shouldPreferGetAndSetNamesOverBareName() {
    PojoField name = field(GetAndBareNameAccessors.class, "name");

    assertThat(name.getGetter().getName(), is("getName"));
    assertThat(name.getSetter().getName(), is("setName"));
  }

  @Test
  public void shouldValidateBareNameAccessors() {
    AttributeHelper.registerFieldPrefix("m");

    ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .build()
        .validate(PojoClassFactory.getPojoClasses(BareNameAccessors.class.getPackage().getName()));
  }

  @Test
  public void shouldNotTakeABareNameMethodReturningAnotherTypeAsSetter() {
    PojoField rate = field(BareNameQueryIsNotASetter.class, "rate");

    assertThat(rate.getGetter().getName(), is("rate"));
    assertThat(rate.hasSetter(), is(false));
  }

  @Test
  public void shouldFailGetterTesterWhenBareNameGetterDoesNotReturnTheField() {
    CommonCode.shouldFailTesterValidation(new GetterTester(), BareNameGetterReturnsWrongValue.class);
  }

  @Test
  public void shouldFailSetterTesterWhenBareNameSetterDoesNotStoreTheValue() {
    CommonCode.shouldFailTesterValidation(new SetterTester(), BareNameSetterIgnoresValue.class,
        BareNameSetterAssignsItsParameter.class);
  }

  @Test
  public void shouldNotTakeAWitherOfAFinalFieldAsSetter() {
    PojoField amount = field(ImmutableWithAWither.class, "amount");

    assertThat(amount.getGetter().getName(), is("amount"));
    assertThat(amount.hasSetter(), is(false));
  }

  @Test
  public void shouldRejectGetterOfAnotherTypeQuietlyOnlyWhenNamedAfterTheField() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(PojoMethodFactory.class);
    try {
      assertThat(field(GettersOfAnotherType.class, "items").hasGetter(), is(false));
      assertThat(field(GettersOfAnotherType.class, "tags").hasGetter(), is(false));

      List<LogEvent> events = spyAppender.getEventsForLogger(PojoMethodFactory.class);
      assertThat(priorityOfRejection(events, "Getter=[items]"), is(LogEvent.Priority.DEBUG));
      assertThat(priorityOfRejection(events, "Getter=[getTags]"), is(LogEvent.Priority.WARN));
    } finally {
      spyAppender.stopCaptureForLogger(PojoMethodFactory.class);
    }
  }

  @Test
  public void shouldRejectAbstractAccessorsQuietlyOnlyWhenNamedAfterTheField() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    SpyAppender spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(PojoMethodFactory.class);
    try {
      assertThat(field(AbstractAccessors.class, "name").hasGetter(), is(false));
      assertThat(field(AbstractAccessors.class, "name").hasSetter(), is(false));
      assertThat(field(AbstractAccessors.class, "label").hasGetter(), is(false));
      assertThat(field(AbstractAccessors.class, "label").hasSetter(), is(false));

      List<LogEvent> events = spyAppender.getEventsForLogger(PojoMethodFactory.class);
      assertThat(priorityOfRejection(events, "Getter=[name]"), is(LogEvent.Priority.DEBUG));
      assertThat(priorityOfRejection(events, "Setter=[name]"), is(LogEvent.Priority.DEBUG));
      assertThat(priorityOfRejection(events, "Getter=[getLabel]"), is(LogEvent.Priority.WARN));
      assertThat(priorityOfRejection(events, "Setter=[setLabel]"), is(LogEvent.Priority.WARN));
    } finally {
      spyAppender.stopCaptureForLogger(PojoMethodFactory.class);
    }
  }

  private static int rejectionsOf(List<LogEvent> events, String getter) {
    int rejections = 0;
    for (LogEvent event : events)
      if (event.getMessage().startsWith(getter))
        rejections++;
    return rejections;
  }

  private static LogEvent.Priority priorityOfRejection(List<LogEvent> events, String getter) {
    for (LogEvent event : events)
      if (event.getMessage().startsWith(getter))
        return event.getPriority();
    throw new AssertionError("No log event for " + getter + " in " + events);
  }

  private static String getterTesterFailure(Class<?> clazz) {
    try {
      new GetterTester().run(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError failure) {
      return failure.getMessage();
    }
    throw new AssertionError(clazz + " passed GetterTester");
  }

  private static PojoField fieldCheckedByBytecode(Class<?> clazz, String fieldName) {
    ScopedConfiguration previous = new ScopedConfiguration(Collections.<RandomGenerator>emptyList(),
        Collections.<String>emptyList(), null, true).enter();
    try {
      return field(clazz, fieldName);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  private static PojoField field(Class<?> clazz, String fieldName) {
    for (PojoField pojoField : PojoClassFactory.getPojoClass(clazz).getPojoFields())
      if (pojoField.getName().equals(fieldName))
        return pojoField;
    throw new AssertionError("No field " + fieldName + " in " + clazz);
  }
}
