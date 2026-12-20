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

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoFieldFilter;
import com.openpojo.reflection.impl.sample.inherited.ABase;
import com.openpojo.reflection.impl.sample.inherited.ABaseInterface;
import com.openpojo.reflection.impl.sample.inherited.AChild;
import com.openpojo.reflection.impl.sample.inherited.AChildOfAListOfStrings;
import com.openpojo.reflection.impl.sample.inherited.ADiamond;
import com.openpojo.reflection.impl.sample.inherited.ADiamondLeft;
import com.openpojo.reflection.impl.sample.inherited.ADiamondRight;
import com.openpojo.reflection.impl.sample.inherited.ADiamondTop;
import com.openpojo.reflection.impl.sample.inherited.AGrandParent;
import com.openpojo.reflection.impl.sample.inherited.ALeaf;
import com.openpojo.reflection.impl.sample.inherited.AListOfStrings;
import com.openpojo.reflection.impl.sample.inherited.AMiddle;
import com.openpojo.reflection.impl.sample.inherited.AParent;
import com.openpojo.reflection.impl.sample.inherited.ARoot;
import com.openpojo.reflection.impl.sample.inherited.ARootInterface;
import com.openpojo.reflection.impl.sample.inherited.ATopInterface;
import com.openpojo.reflection.impl.sample.inherited.AnEnumWithAConstantBody;
import com.openpojo.reflection.impl.sample.inherited.AnEnumWithAField;
import com.openpojo.reflection.impl.sample.inherited.AnInterface;
import com.openpojo.reflection.impl.sample.inherited.AnotherInterface;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;

/**
 * Pins {@link PojoClass#getAllPojoFields(PojoFieldFilter...)},
 * {@link PojoClass#getInheritedPojoFields(PojoFieldFilter...)} and their overloads that stop at a given type (#101).
 */
public class PojoClassInheritedFieldsTest {
  private static final PojoFieldFilter NOT_STATIC = field -> !field.isStatic();
  private static final PojoFieldFilter NOT_FROM_AN_INTERFACE = field -> !field.getDeclaringPojoClass().isInterface();
  private static final Class<?>[] THE_WALK_FROM_A_LEAF = { AnInterface.class, ATopInterface.class,
      AnotherInterface.class, AMiddle.class, ABase.class, ABaseInterface.class, ARoot.class, ARootInterface.class };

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
  public void aSyntheticFieldOfASuperclassIsInherited() {
    boolean found = false;
    for (final PojoField field : getPojoClass(AnEnumWithAConstantBody.ONE.getClass()).getInheritedPojoFields())
      found |= field.isSynthetic() && field.getDeclaringPojoClass().getClazz() == AnEnumWithAConstantBody.class;
    Assert.assertTrue(found);
  }

  @Test
  public void aClassWhoseSuperclassIsObjectInheritsNone() {
    assertInheritsNone(AGrandParent.class);
  }

  @Test
  public void eachTypeIsFollowedByItsInterfacesThenItsSuperclass() {
    Assert.assertEquals(fieldsOf(THE_WALK_FROM_A_LEAF), getPojoClass(ALeaf.class).getInheritedPojoFields());

    final List<PojoField> all = fieldsOf(ALeaf.class);
    all.addAll(fieldsOf(THE_WALK_FROM_A_LEAF));
    Assert.assertEquals(all, getPojoClass(ALeaf.class).getAllPojoFields());
  }

  @Test
  public void anInterfaceReachedTwiceIsListedOnce() {
    int found = 0;
    for (final PojoField field : getPojoClass(ALeaf.class).getAllPojoFields())
      if (field.getName().equals("INTERFACE_CONSTANT"))
        found++;
    Assert.assertEquals(1, found);
  }

  @Test
  public void anInterfaceTwoInterfacesExtendIsListedOnceAfterTheFirst() {
    Assert.assertEquals(fieldsOf(ADiamondLeft.class, ADiamondTop.class, ADiamondRight.class),
        getPojoClass(ADiamond.class).getInheritedPojoFields());
  }

  @Test
  public void anInterfaceInheritsTheFieldsOfTheInterfacesItExtends() {
    Assert.assertEquals(fieldsOf(ATopInterface.class), getPojoClass(AnInterface.class).getInheritedPojoFields());
    Assert.assertEquals(fieldsOf(AnInterface.class, ATopInterface.class),
        getPojoClass(AnInterface.class).getAllPojoFields());
  }

  @Test
  public void theWalkGoesOnThroughJdkClasses() {
    final List<PojoField> inherited = getPojoClass(AChildOfAListOfStrings.class).getInheritedPojoFields();
    final List<PojoField> nearest = fieldsOf(AListOfStrings.class, ArrayList.class);

    Assert.assertEquals(nearest, inherited.subList(0, nearest.size()));
    Assert.assertTrue(declaredBy(inherited, "modCount", java.util.AbstractList.class));
  }

  @Test
  public void theIsAccessibleFilterKeepsOnlyTheFieldsThatCanBeReached() {
    final List<PojoField> reachable =
        getPojoClass(AChildOfAListOfStrings.class).getInheritedPojoFields(PojoField::isAccessible);

    Assert.assertEquals(fieldsOf(AListOfStrings.class), reachable.subList(0, fieldsOf(AListOfStrings.class).size()));
    for (final PojoField field : reachable)
      Assert.assertTrue(field + " can not be reached", field.isAccessible());
  }

  @Test
  public void anEnumInheritsTheFieldsOfEnum() {
    final List<PojoField> inherited = getPojoClass(AnEnumWithAField.class).getInheritedPojoFields();
    Assert.assertTrue(declaredBy(inherited, "name", Enum.class));
    Assert.assertTrue(declaredBy(inherited, "ordinal", Enum.class));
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
  public void aPrimitiveIsNotAnObject() {
    try {
      getPojoClass(int.class).getInheritedPojoFields(Object.class);
    } catch (IllegalArgumentException expected) {
      Assert.assertEquals("upTo=[java.lang.Object] is neither [int] nor one of its supertypes", expected.getMessage());
      return;
    }
    Assert.fail("getInheritedPojoFields(Object.class) accepted a primitive");
  }

  @Test
  public void upToAClassStopsTheSuperclassesThereAndKeepsTheInterfacesOfEveryClassWalked() {
    Assert.assertEquals(fieldsOf(AnInterface.class, ATopInterface.class, AnotherInterface.class, AMiddle.class,
        ABase.class, ABaseInterface.class), getPojoClass(ALeaf.class).getInheritedPojoFields(ABase.class));
    Assert.assertEquals(fieldsOf(ALeaf.class, AnInterface.class, ATopInterface.class, AnotherInterface.class,
        AMiddle.class, ABase.class, ABaseInterface.class), getPojoClass(ALeaf.class).getAllPojoFields(ABase.class));
    Assert.assertEquals(fieldsOf(AnInterface.class, ATopInterface.class, AnotherInterface.class, AMiddle.class),
        getPojoClass(ALeaf.class).getInheritedPojoFields(AMiddle.class));
  }

  @Test
  public void theResultUpToAnyTypeIsTheStartOfTheWholeWalk() {
    final List<PojoField> whole = getPojoClass(ALeaf.class).getInheritedPojoFields();
    for (final Class<?> upTo : listOf(ALeaf.class, AMiddle.class, ABase.class, ARoot.class, Object.class,
        AnInterface.class, ATopInterface.class, AnotherInterface.class, ABaseInterface.class, ARootInterface.class)) {
      final List<PojoField> upToFields = getPojoClass(ALeaf.class).getInheritedPojoFields(upTo);
      Assert.assertEquals("upTo " + upTo, whole.subList(0, upToFields.size()), upToFields);
    }
  }

  @Test
  public void upToAJdkClassStopsThere() {
    Assert.assertEquals(fieldsOf(AListOfStrings.class, ArrayList.class),
        getPojoClass(AChildOfAListOfStrings.class).getInheritedPojoFields(ArrayList.class));
    Assert.assertEquals(fieldsOf(Enum.class), getPojoClass(AnEnumWithAField.class).getInheritedPojoFields(Enum.class));
  }

  @Test
  public void upToAClassOfYourOwnStopsBeforeTheJdk() {
    Assert.assertEquals(fieldsOf(AListOfStrings.class),
        getPojoClass(AChildOfAListOfStrings.class).getInheritedPojoFields(AListOfStrings.class));
  }

  @Test
  public void upToAnInterfaceStopsAtTheLastClassThatImplementsIt() {
    final List<PojoField> upToTheLastClass = fieldsOf(AnInterface.class, ATopInterface.class, AnotherInterface.class,
        AMiddle.class, ABase.class, ABaseInterface.class);
    Assert.assertEquals(upToTheLastClass, getPojoClass(ALeaf.class).getInheritedPojoFields(AnInterface.class));
    Assert.assertEquals(upToTheLastClass, getPojoClass(ALeaf.class).getInheritedPojoFields(ATopInterface.class));
  }

  @Test
  public void upToAnInterfaceOnlyTheClassItselfImplementsWalksOnlyItsInterfaces() {
    Assert.assertEquals(fieldsOf(AnInterface.class, ATopInterface.class, AnotherInterface.class),
        getPojoClass(ALeaf.class).getInheritedPojoFields(AnotherInterface.class));
  }

  @Test
  public void anInterfaceWalksItsWholeTreeWhateverUpTo() {
    Assert.assertEquals(fieldsOf(ATopInterface.class),
        getPojoClass(AnInterface.class).getInheritedPojoFields(ATopInterface.class));
    Assert.assertEquals(fieldsOf(ATopInterface.class),
        getPojoClass(AnInterface.class).getInheritedPojoFields(AnInterface.class));
    Assert.assertEquals(fieldsOf(AnInterface.class, ATopInterface.class),
        getPojoClass(AnInterface.class).getAllPojoFields(AnInterface.class));
  }

  @Test
  public void upToAnInterfaceAJdkClassImplementsStopsAtTheLastClassThatImplementsIt() {
    final List<PojoField> serializable =
        getPojoClass(AChildOfAListOfStrings.class).getInheritedPojoFields(Serializable.class);

    Assert.assertEquals(fieldsOf(AListOfStrings.class, ArrayList.class, Serializable.class), serializable);
    Assert.assertFalse(declaredBy(serializable, "modCount", java.util.AbstractList.class));
  }

  @Test
  public void upToTheClassItselfInheritsOnlyTheFieldsOfItsInterfaces() {
    Assert.assertEquals(fieldsOf(AnInterface.class, ATopInterface.class, AnotherInterface.class),
        getPojoClass(ALeaf.class).getInheritedPojoFields(ALeaf.class));
    Assert.assertEquals(fieldsOf(ALeaf.class, AnInterface.class, ATopInterface.class, AnotherInterface.class),
        getPojoClass(ALeaf.class).getAllPojoFields(ALeaf.class));
    assertInheritsNone(AGrandParent.class, AGrandParent.class);
  }

  @Test
  public void upToObjectIsTheWholeWalk() {
    final PojoClass pojoClass = getPojoClass(ALeaf.class);
    Assert.assertEquals(pojoClass.getInheritedPojoFields(), pojoClass.getInheritedPojoFields(Object.class));
    Assert.assertEquals(pojoClass.getAllPojoFields(), pojoClass.getAllPojoFields(Object.class));
  }

  @Test
  public void upToATypeTheClassIsNotIsRefused() {
    try {
      getPojoClass(ALeaf.class).getInheritedPojoFields(String.class);
    } catch (IllegalArgumentException expected) {
      Assert.assertEquals("upTo=[java.lang.String] is neither [" + ALeaf.class.getName()
          + "] nor one of its supertypes", expected.getMessage());
      return;
    }
    Assert.fail("getInheritedPojoFields(String.class) accepted a type ALeaf is not");
  }

  @Test
  public void allPojoFieldsUpToATypeTheClassIsNotIsRefused() {
    try {
      getPojoClass(ALeaf.class).getAllPojoFields(AChild.class);
    } catch (IllegalArgumentException expected) {
      Assert.assertEquals("upTo=[" + AChild.class.getName() + "] is neither [" + ALeaf.class.getName()
          + "] nor one of its supertypes", expected.getMessage());
      return;
    }
    Assert.fail("getAllPojoFields(AChild.class) accepted a type ALeaf is not");
  }

  @Test
  public void aBareNullIsANullFilterArrayNotANullUpTo() {
    final PojoClass pojoClass = getPojoClass(ALeaf.class);
    Assert.assertEquals(pojoClass.getInheritedPojoFields(), pojoClass.getInheritedPojoFields(null));
    Assert.assertEquals(pojoClass.getAllPojoFields(), pojoClass.getAllPojoFields(null));
  }

  @Test
  public void upToNullIsRefused() {
    try {
      getPojoClass(ALeaf.class).getInheritedPojoFields((Class<?>) null);
    } catch (IllegalArgumentException expected) {
      Assert.assertEquals("upTo can not be null", expected.getMessage());
      return;
    }
    Assert.fail("getInheritedPojoFields(null) accepted a null upTo");
  }

  @Test
  public void allPojoFieldsUpToNullIsRefused() {
    try {
      getPojoClass(ALeaf.class).getAllPojoFields((Class<?>) null);
    } catch (IllegalArgumentException expected) {
      Assert.assertEquals("upTo can not be null", expected.getMessage());
      return;
    }
    Assert.fail("getAllPojoFields(null) accepted a null upTo");
  }

  @Test
  public void aFilterLeavesOutTheFieldsItExcludes() {
    Assert.assertEquals(listOf("leafField", "middleField", "baseField", "rootField"),
        namesOf(getPojoClass(ALeaf.class).getAllPojoFields(NOT_STATIC)));
    Assert.assertEquals(listOf("middleField", "baseField", "rootField"),
        namesOf(getPojoClass(ALeaf.class).getInheritedPojoFields(NOT_FROM_AN_INTERFACE)));
  }

  @Test
  public void aFieldIsKeptOnlyWhenEveryFilterIncludesIt() {
    final PojoFieldFilter notMiddle = field -> !field.getName().equals("middleField");
    Assert.assertEquals(listOf("leafField", "baseField", "rootField"),
        namesOf(getPojoClass(ALeaf.class).getAllPojoFields(NOT_STATIC, notMiddle)));
  }

  @Test
  public void filtersApplyUpToAType() {
    Assert.assertEquals(listOf("middleField", "baseField"),
        namesOf(getPojoClass(ALeaf.class).getInheritedPojoFields(AnInterface.class, NOT_STATIC)));
    Assert.assertEquals(listOf("leafField", "middleField"),
        namesOf(getPojoClass(ALeaf.class).getAllPojoFields(AMiddle.class, NOT_FROM_AN_INTERFACE)));
  }

  @Test
  public void aFilterGivenWithUpToLeavesOutWhatItExcludes() {
    final PojoClass pojoClass = getPojoClass(ALeaf.class);
    final List<PojoField> expected = new ArrayList<PojoField>(pojoClass.getAllPojoFields(AMiddle.class));
    Assert.assertTrue(expected.removeAll(fieldsOf(AMiddle.class)));

    Assert.assertEquals(expected,
        pojoClass.getAllPojoFields(AMiddle.class, field -> !field.getName().equals("middleField")));
  }

  @Test
  public void aNullFilterArrayFiltersNothing() {
    final PojoClass pojoClass = getPojoClass(ALeaf.class);
    Assert.assertEquals(pojoClass.getAllPojoFields(), pojoClass.getAllPojoFields((PojoFieldFilter[]) null));
    Assert.assertEquals(pojoClass.getInheritedPojoFields(),
        pojoClass.getInheritedPojoFields((PojoFieldFilter[]) null));
    Assert.assertEquals(pojoClass.getAllPojoFields(ABase.class),
        pojoClass.getAllPojoFields(ABase.class, (PojoFieldFilter[]) null));
  }

  @Test
  public void aFilterAlsoLeavesOutTheClassOwnFields() {
    Assert.assertEquals(listOf("middleField", "baseField", "rootField"),
        namesOf(getPojoClass(ALeaf.class).getAllPojoFields(NOT_STATIC, field -> !field.getName().equals("leafField"))));
  }

  @Test
  public void aNullFilterIsSkipped() {
    Assert.assertEquals(listOf("leafField", "middleField", "baseField", "rootField"),
        namesOf(getPojoClass(ALeaf.class).getAllPojoFields(NOT_STATIC, null)));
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
  public void aFilteredResultCanNotBeModifiedEither() {
    try {
      getPojoClass(ALeaf.class).getAllPojoFields(ABase.class, NOT_STATIC).clear();
    } catch (UnsupportedOperationException expected) {
      return;
    }
    Assert.fail("getAllPojoFields(ABase.class, filter) returned a list that can be modified");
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

  private static void assertInheritsNone(final Class<?> clazz, final Class<?> upTo) {
    final PojoClass pojoClass = getPojoClass(clazz);
    Assert.assertEquals(Collections.<PojoField>emptyList(), pojoClass.getInheritedPojoFields(upTo));
    Assert.assertEquals(pojoClass.getPojoFields(), pojoClass.getAllPojoFields(upTo));
  }

  private static void assertHasNoFields(final Class<?> clazz) {
    final PojoClass pojoClass = getPojoClass(clazz);
    Assert.assertEquals(Collections.<PojoField>emptyList(), pojoClass.getAllPojoFields());
    Assert.assertEquals(Collections.<PojoField>emptyList(), pojoClass.getInheritedPojoFields());
  }

  private static boolean declaredBy(final List<PojoField> fields, final String name, final Class<?> declaringClass) {
    for (final PojoField field : fields)
      if (field.getName().equals(name) && field.getDeclaringPojoClass().getClazz() == declaringClass)
        return true;
    return false;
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
