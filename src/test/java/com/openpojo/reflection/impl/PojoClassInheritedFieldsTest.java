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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.sample.inherited.AChild;
import com.openpojo.reflection.impl.sample.inherited.AChildOfAListOfStrings;
import com.openpojo.reflection.impl.sample.inherited.AGrandParent;
import com.openpojo.reflection.impl.sample.inherited.AListOfStrings;
import com.openpojo.reflection.impl.sample.inherited.AParent;
import com.openpojo.reflection.impl.sample.inherited.AnEnumWithAField;
import com.openpojo.reflection.impl.sample.inherited.AnInterfaceWithAConstant;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;

/**
 * Pins {@link PojoClass#getAllPojoFields()} and {@link PojoClass#getInheritedPojoFields()} (#101).
 */
public class PojoClassInheritedFieldsTest {

  @Test
  public void allPojoFieldsAreTheClassOwnFieldsThenEachSuperclassNearestFirst() {
    Assert.assertEquals(fieldsOf(AChild.class, AParent.class, AGrandParent.class),
        getPojoClass(AChild.class).getAllPojoFields());
  }

  @Test
  public void inheritedPojoFieldsAreEachSuperclassFieldsNearestFirst() {
    Assert.assertEquals(fieldsOf(AParent.class, AGrandParent.class),
        getPojoClass(AChild.class).getInheritedPojoFields());
  }

  @Test
  public void anAbstractClassInheritsLikeAnyOtherClass() {
    Assert.assertEquals(fieldsOf(AGrandParent.class), getPojoClass(AParent.class).getInheritedPojoFields());
    Assert.assertEquals(fieldsOf(AParent.class, AGrandParent.class), getPojoClass(AParent.class).getAllPojoFields());
  }

  @Test
  public void aShadowedFieldIsKeptBesideTheFieldThatShadowsIt() {
    final List<Class<?>> declaringClasses = new ArrayList<Class<?>>();
    for (final PojoField field : getPojoClass(AChild.class).getAllPojoFields())
      if (field.getName().equals("shadowedField"))
        declaringClasses.add(field.getDeclaringPojoClass().getClazz());

    Assert.assertEquals(listOf(AChild.class, AParent.class, AGrandParent.class), declaringClasses);
  }

  @Test
  public void aStaticFieldOfASuperclassIsInherited() {
    Assert.assertTrue(namesOf(getPojoClass(AChild.class).getInheritedPojoFields()).contains("grandParentStaticField"));
  }

  @Test
  public void aClassWhoseSuperclassIsObjectInheritsNone() {
    assertInheritsNone(AGrandParent.class);
  }

  @Test
  public void theWalkStopsAtTheFirstJdkSuperclass() {
    Assert.assertEquals(fieldsOf(AListOfStrings.class),
        getPojoClass(AChildOfAListOfStrings.class).getInheritedPojoFields());
    Assert.assertEquals(fieldsOf(AChildOfAListOfStrings.class, AListOfStrings.class),
        getPojoClass(AChildOfAListOfStrings.class).getAllPojoFields());
  }

  @Test
  public void aClassThatExtendsAJdkClassInheritsNone() {
    assertInheritsNone(AListOfStrings.class);
  }

  @Test
  public void aJdkClassInheritsNoneButKeepsItsOwnFields() {
    Assert.assertFalse(getPojoClass(ArrayList.class).getPojoFields().isEmpty());
    assertInheritsNone(ArrayList.class);
  }

  @Test
  public void anEnumInheritsNothingFromEnum() {
    assertInheritsNone(AnEnumWithAField.class);
  }

  @Test
  public void anInterfaceHasOnlyItsOwnConstants() {
    Assert.assertEquals(listOf("CONSTANT"), namesOf(getPojoClass(AnInterfaceWithAConstant.class).getAllPojoFields()));
    assertInheritsNone(AnInterfaceWithAConstant.class);
  }

  @Test
  public void objectHasNoFields() {
    assertHasNoFields(Object.class);
  }

  @Test
  public void anArrayHasNoFields() {
    assertHasNoFields(String[].class);
  }

  @Test
  public void aPrimitiveHasNoFields() {
    assertHasNoFields(int.class);
  }

  @Test
  public void allPojoFieldsCanNotBeModified() {
    try {
      getPojoClass(AChild.class).getAllPojoFields().clear();
    } catch (UnsupportedOperationException expected) {
      return;
    }
    Assert.fail("getAllPojoFields() returned a list that can be modified");
  }

  @Test
  public void inheritedPojoFieldsCanNotBeModified() {
    try {
      getPojoClass(AChild.class).getInheritedPojoFields().clear();
    } catch (UnsupportedOperationException expected) {
      return;
    }
    Assert.fail("getInheritedPojoFields() returned a list that can be modified");
  }

  @Test
  public void anEmptyResultCanNotBeModifiedEither() {
    try {
      getPojoClass(Object.class).getInheritedPojoFields().add(null);
    } catch (UnsupportedOperationException expected) {
      return;
    }
    Assert.fail("getInheritedPojoFields() returned a list that can be modified");
  }

  private static void assertInheritsNone(final Class<?> clazz) {
    final PojoClass pojoClass = getPojoClass(clazz);
    Assert.assertEquals(Collections.<PojoField>emptyList(), pojoClass.getInheritedPojoFields());
    Assert.assertEquals(pojoClass.getPojoFields(), pojoClass.getAllPojoFields());
  }

  private static void assertHasNoFields(final Class<?> clazz) {
    final PojoClass pojoClass = getPojoClass(clazz);
    Assert.assertEquals(Collections.<PojoField>emptyList(), pojoClass.getAllPojoFields());
    Assert.assertEquals(Collections.<PojoField>emptyList(), pojoClass.getInheritedPojoFields());
  }

  private static List<PojoField> fieldsOf(final Class<?>... classes) {
    final List<PojoField> fields = new ArrayList<PojoField>();
    for (final Class<?> clazz : classes)
      fields.addAll(getPojoClass(clazz).getPojoFields());
    return fields;
  }

  private static List<String> namesOf(final List<PojoField> fields) {
    final List<String> names = new ArrayList<String>();
    for (final PojoField field : fields)
      names.add(field.getName());
    return names;
  }

  @SafeVarargs
  private static <T> List<T> listOf(final T... elements) {
    final List<T> list = new ArrayList<T>();
    Collections.addAll(list, elements);
    return list;
  }
}
