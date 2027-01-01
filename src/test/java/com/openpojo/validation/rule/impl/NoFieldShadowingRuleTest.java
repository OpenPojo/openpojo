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

package com.openpojo.validation.rule.impl;

import java.util.List;
import java.util.logging.Logger;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.sampleclasses.NoShadowAppException;
import com.openpojo.validation.rule.impl.sampleclasses.NoShadowAChildWithFieldShadowing;
import com.openpojo.validation.rule.impl.sampleclasses.NoShadowAParentClassWithOneField;
import com.openpojo.validation.rule.impl.sampleclasses.NoShadowChildOfChildOfSerializable;
import com.openpojo.validation.rule.impl.sampleclasses.NoShadowChildOfSerializable;
import com.openpojo.validation.rule.impl.sampleclasses.NoShadowSerializableChild;
import com.openpojo.validation.rule.impl.sampleclasses.NoShadowSerializableParent;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.Matchers.is;

/**
 * @author oshoukry
 */
public class NoFieldShadowingRuleTest {
  private Validator validator;

  @Before
  public void setup() {
    validator = ValidatorBuilder
        .create()
        .with(new NoFieldShadowingRule())
        .build();
  }

  @Test
  public void aClassWithoutFields() {
    PojoClass aClassWithoutFields = PojoClassFactory.getPojoClass(AClassWithSyntheticField.class);
    validator.validate(aClassWithoutFields);
  }

  private class AClassWithSyntheticField {
  }

  @Test
  public void aClassWithSyntheticFieldShadowing() {
    PojoClass aClassWithSyntheticFieldShadowing = PojoClassFactory.getPojoClass(AClassWithSyntheticFieldShadowing.class);
    validator.validate(aClassWithSyntheticFieldShadowing);

  }

  private class AClassWithSyntheticFieldShadowing extends AClassWithSyntheticField {
  }

  @Test
  public void ensureAParentClassWithOneFieldSampleClassIsAccurate() {
    PojoClass aParentClassWithOneField = PojoClassFactory.getPojoClass(NoShadowAParentClassWithOneField.class);
    List<PojoField> pojoFields = aParentClassWithOneField.getPojoFields();
    Assert.assertThat(pojoFields.size(), is(1));
    Assert.assertThat(pojoFields.get(0).getName(), is("aField"));
  }

  @Test
  public void ensureAChildWithFieldShadowingIsAccurateWW() {
    PojoClass aChildWithFieldShadowing = PojoClassFactory.getPojoClass(NoShadowAChildWithFieldShadowing.class);
    List<PojoField> pojoFields = aChildWithFieldShadowing.getPojoFields();
    Assert.assertThat(pojoFields.size(), is(1));
    Assert.assertThat(pojoFields.get(0).getName(), is("aField"));
  }

  @Test
  public void aChildWithFieldShadowingShouldFail() {
    PojoClass aChildWithFieldShadowing = PojoClassFactory.getPojoClass(NoShadowAChildWithFieldShadowing.class);
    try {
      validator.validate(aChildWithFieldShadowing);
      Assert.fail("Expected [NoShadowAChildWithFieldShadowing.class] to fail NoFieldShadowRule but didn't");
    } catch (AssertionError ae) {
      Assert.assertEquals("Field=[PojoFieldImpl " +
          "[field=private java.lang.String com.openpojo.validation.rule.impl.sampleclasses.NoShadowAChildWithFieldShadowing.aField, " +
          "fieldGetter=null, " +
          "fieldSetter=null]] " +
          "shadows field with the same name in " +
          "parent class=[[PojoFieldImpl [" +
          "field=private java.lang.String com.openpojo.validation.rule.impl.sampleclasses.NoShadowAParentClassWithOneField.aField, " +
          "fieldGetter=null," +
          " fieldSetter=null]]]", ae.getMessage());
    }
  }

  @Test
  public void preConfiguredShadowFieldsSkipped() {
    PojoClass aChildWithFieldShadowing = PojoClassFactory.getPojoClass(NoShadowAChildWithFieldShadowing.class);
    validator = ValidatorBuilder
        .create()
        .with(new NoFieldShadowingRule("aField"))
        .build();
    validator.validate(aChildWithFieldShadowing);
  }

  @Test
  public void nonMatchingSkipFieldsHaveNoEffect() {
    PojoClass aChildWithFieldShadowing = PojoClassFactory.getPojoClass(NoShadowAChildWithFieldShadowing.class);
    validator = ValidatorBuilder
        .create()
        .with(new NoFieldShadowingRule("a non existing field name"))
        .build();
    try {
      validator.validate(aChildWithFieldShadowing);
      Assert.fail("Should've failed shadow check");
    } catch (AssertionError ignored) {

    }
  }

  @Test
  public void aStaticFieldNamedAsAStaticFieldOfAParentIsLeftAlone() {
    validator.validate(PojoClassFactory.getPojoClass(AChildWithItsOwnLogger.class));
  }

  @Test
  public void aStaticFieldNamedAsAStaticFieldItInheritsIsLeftAloneToo() {
    validator.validate(PojoClassFactory.getPojoClass(AChildWithItsOwnPublicConstant.class));
  }

  @Test
  public void anInstanceFieldNamedAsAStaticFieldOfAParentShouldFail() {
    shouldFailNamingTheField(AChildWithAnInstanceFieldNamedAsAStaticOne.class, "shared");
  }

  @Test
  public void aStaticFieldNamedAsAnInstanceFieldOfAParentShouldFail() {
    shouldFailNamingTheField(AChildWithAStaticFieldNamedAsAnInstanceOne.class, "name");
  }

  @Test
  public void aStaticFieldOverAStaticFieldOfAParentAndAnInstanceFieldOfAGrandparentShouldFail() {
    shouldFailNamingTheField(AChildOfAParentWithAStaticField.class, "shared");
  }

  @Test
  public void anEnumFieldNamedNameIsNotShadowingThePrivateFieldOfEnum() {
    validator.validate(PojoClassFactory.getPojoClass(Colour.class));
  }

  @Test
  public void anExceptionFieldNamedCauseIsNotShadowingThePrivateFieldOfThrowable() {
    validator.validate(PojoClassFactory.getPojoClass(NoShadowAppException.class));
  }

  private enum Colour {
    RED("Red");
    @SuppressWarnings("unused")
    private final String name;
    Colour(String name) { this.name = name; }
  }

  private void shouldFailNamingTheField(Class<?> child, String fieldName) {
    try {
      validator.validate(PojoClassFactory.getPojoClass(child));
    } catch (AssertionError expected) {
      String message = expected.getMessage();
      Assert.assertTrue(message, message.contains(child.getName() + "." + fieldName + ","));
      Assert.assertTrue(message, message.contains("shadows field with the same name in parent class="));
      return;
    }
    Assert.fail("Expected [" + child.getName() + "] to fail NoFieldShadowingRule but didn't");
  }

  @SuppressWarnings("unused")
  private static class AParentWithALogger {
    private static final Logger LOG = Logger.getLogger(AParentWithALogger.class.getName());
    public static final String TYPE = "parent";
    private static String shared;
    private String name;
  }

  @SuppressWarnings("unused")
  private static class AChildWithItsOwnLogger extends AParentWithALogger {
    private static final Logger LOG = Logger.getLogger(AChildWithItsOwnLogger.class.getName());
  }

  private static class AChildWithItsOwnPublicConstant extends AParentWithALogger {
    public static final String TYPE = "child";
  }

  @SuppressWarnings("unused")
  private static class AChildWithAnInstanceFieldNamedAsAStaticOne extends AParentWithALogger {
    private String shared;
  }

  @SuppressWarnings("unused")
  private static class AChildWithAStaticFieldNamedAsAnInstanceOne extends AParentWithALogger {
    private static String name;
  }

  @SuppressWarnings("unused")
  private static class AGrandparentWithAnInstanceField {
    private String shared;
  }

  @SuppressWarnings("unused")
  private static class AParentWithAStaticField extends AGrandparentWithAnInstanceField {
    private static String shared;
  }

  @SuppressWarnings("unused")
  private static class AChildOfAParentWithAStaticField extends AParentWithAStaticField {
    private static String shared;
  }

  @Test
  public void shouldNotAddserialVersionUIDToShadowFieldList() {
    validator.validate(PojoClassFactory.getPojoClass(NoShadowSerializableChild.class));
  }

  @Test
  public void shouldNotAddserialVersionUIDFromChildOfSerializableWithoutInterfaceToShadowFieldList() {
    validator.validate(PojoClassFactory.getPojoClass(NoShadowChildOfSerializable.class));
  }

  @Test
  public void shouldNotAddserialVersionUIDFromChildOfChildOfSerializableWithoutInterfaceToShadowFieldList() {
    validator.validate(PojoClassFactory.getPojoClass(NoShadowChildOfChildOfSerializable.class));
  }

  @Test
  public void shouldNotAddAserialVersionUIDThatIsNotStaticToShadowFieldList() {
    validator.validate(PojoClassFactory.getPojoClass(ASerializableChildWithAnInstanceSerialVersionUID.class));
  }

  @SuppressWarnings({ "serial", "unused" })
  private static class ASerializableChildWithAnInstanceSerialVersionUID extends NoShadowSerializableParent {
    private long serialVersionUID = 1L;
  }

}
