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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.ValidatorBuilder;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;

/**
 * A setter that fails SetterTester is told what it did: it changed another field to the value, changed no field of
 * the class to it, or changed its own field to another value than the one it was given.
 */
public class SetterFailureSaysWhatTheSetterDidTest {
  private static final String SEED = " (random values from ValidatorBuilder.withSeed(7L))";

  @Test
  public void aSetterThatStoresItsValueInAnotherFieldIsToldWhichField() {
    assertThat(failureOf(StoresInAnotherField.class), containsString("]]]: [setCity(..)] changed field"
        + " [street] to the value instead" + SEED));
  }

  @Test
  public void aSetterThatStoresNothingIsToldItChangedNoFieldToTheValue() {
    assertThat(failureOf(StoresNothing.class), containsString("]]]: [setCity(..)] changed no field its"
        + " class declares to the value" + SEED));
  }

  @Test
  public void aValueStoredInAnInheritedFieldIsNotNamed() {
    assertThat(failureOf(StoresInAnInheritedField.class), containsString("]]]: [setCity(..)] changed no field its"
        + " class declares to the value" + SEED));
  }

  @Test
  public void aSetterThatStoresAnotherValueIsToldSo() {
    assertThat(failureOf(StoresAnotherValue.class), containsString("]]]: [setCity(..)] changed its field"
        + " to another value than the one it was given" + SEED));
  }

  @Test
  public void aSetterThatStoresACopyTheTesterTakesForAnotherValueIsToldSo() {
    assertThat(failureOf(StoresACopy.class), containsString("]]]: [setOwner(..)] changed its field to another value"
        + " than the one it was given" + SEED));
  }

  @Test
  public void aFieldThatAlreadyHeldTheValueIsNotNamed() {
    assertThat(failureOf(BooleanStoredInAnotherField.class), containsString(": [setOpen(..)] changed field [locked]"
        + " to the value instead" + SEED));
  }

  @Test
  public void aSetterThatWritesAFieldAlreadyHoldingTheValueIsToldItChangedNoFieldToTheValue() {
    boolean changedNoField = false;
    boolean changedTheOther = false;
    for (long seed = 1; seed <= 64; seed++) {
      String failure = failureOf(WritesAFieldThatMayHoldTheValue.class, seed);
      assertThat(failure, not(containsString(AccessorHint.SECOND_ON_THE_SAME_INSTANCE)));
      // how the expected value is written depends on the test framework found: <false> or [false]
      if (failure.contains("<false>") || failure.contains("[false]")) {
        assertThat(failure, containsString("]]]: [setSecond(..)] changed field [first] to the value instead"));
        changedTheOther = true;
      } else {
        assertThat(failure, containsString("]]]: [setSecond(..)] changed no field its class declares to the value"));
        changedNoField = true;
      }
    }
    Assert.assertTrue("No seed drew true first", changedNoField);
    Assert.assertTrue("No seed drew false first", changedTheOther);
  }

  @Test
  public void aFieldOfAnotherTypeIsNotAskedWhetherItEqualsTheValue() {
    assertThat(failureOf(BesideAFieldWhoseEqualsThrows.class), containsString("]]]: [setCity(..)] changed no field"
        + " its class declares to the value" + SEED));
  }

  @Test
  public void aSetterThatKeepsItsFirstValueIsToldItChangedNoFieldToTheValue() {
    assertThat(failureOf(NeverStoresFalse.class), containsString("]]], the second value tested on the same instance:"
        + " [setOpen(..)] changed no field its class declares to the value" + SEED));
  }

  @Test
  public void aSetterThatChangesTheObjectItsFieldHoldsIsToldItChangedNoFieldToTheValue() {
    assertThat(failureOf(ChangesItsFieldsObject.class), containsString("]]]: [setBox(..)] changed no field its"
        + " class declares to the value" + SEED));
  }

  @Test
  public void aSetterNamedAfterItsFieldIsToldWhatItDidAndThenWhyItWasTaken() {
    assertThat(failureOf(NamedAfterItsField.class), containsString("]]]: [city(..)] changed field [street] to the"
        + " value instead. [city(..)] is named after the field, so it was taken as its setter"));
  }

  @Test
  public void aWitherIsNotToldWhatASetterDid() {
    String failure = failureOf(WitherThatDropsItsValue.class);

    assertThat(failure, containsString("Wither test failed, non equal value on the instance it returned"));
    assertThat(failure, not(containsString("to the value")));
  }

  @Test
  public void aFieldThatCannotBeReachedIsNotRead() {
    new SetterTester().run(withAFieldThatCannotBeReached(PojoClassFactory.getPojoClass(StoresItsValue.class)));
  }

  /**
   * The class as OpenPojo sees it, with one more field that cannot be reached and has no setter: as a private field
   * beside a public one, in a package its module exports and does not open.
   */
  private static PojoClass withAFieldThatCannotBeReached(final PojoClass pojoClass) {
    final List<PojoField> fields = new ArrayList<PojoField>(pojoClass.getPojoFields());
    fields.add((PojoField) Proxy.newProxyInstance(PojoField.class.getClassLoader(), new Class<?>[] { PojoField.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) {
            if (method.getName().equals("isAccessible") || method.getName().equals("hasSetter"))
              return false;
            if (method.getName().equals("getName") || method.getName().equals("toString"))
              return "unreachable";
            throw ReflectionException.getInstance("Cannot reach the field to call " + method.getName());
          }
        }));
    return (PojoClass) Proxy.newProxyInstance(PojoClass.class.getClassLoader(), new Class<?>[] { PojoClass.class },
        new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getName().equals("getPojoFields"))
              return fields;
            try {
              return method.invoke(pojoClass, args);
            } catch (InvocationTargetException thrown) {
              throw thrown.getCause();
            }
          }
        });
  }

  private static String failureOf(Class<?> clazz) {
    return failureOf(clazz, 7);
  }

  private static String failureOf(Class<?> clazz, long seed) {
    try {
      ValidatorBuilder.create().with(new SetterTester()).withSeed(seed).build()
          .validate(PojoClassFactory.getPojoClass(clazz));
    } catch (AssertionError expected) {
      return expected.getMessage();
    }
    Assert.fail(clazz.getSimpleName() + " passed SetterTester");
    return null;
  }

  public static class StoresItsValue {
    private String city;

    public void setCity(String city) {
      this.city = city;
    }
  }

  public static class StoresInAnotherField {
    private String street;
    private String city;

    public void setCity(String city) {
      this.street = city;
    }
  }

  public static class WithAStreet {
    protected String street;
  }

  public static class StoresInAnInheritedField extends WithAStreet {
    private String city;

    public void setCity(String city) {
      this.street = city;
    }
  }

  public static class StoresNothing {
    private String street;
    private String city;

    public void setCity(String city) {
    }
  }

  public static class StoresAnotherValue {
    private String street;
    private String city;

    public void setCity(String city) {
      this.city = city + "!";
    }
  }

  /**
   * The copy equals the value it was made of by its business key, while SetterTester expects the value itself.
   */
  public static class StoresACopy {
    private Owner owner;

    public void setOwner(Owner owner) {
      this.owner = new Owner(owner);
    }
  }

  public static class Owner {
    @BusinessKey
    private String name;

    public Owner() {
    }

    public Owner(Owner other) {
      this.name = other.name;
    }

    @Override
    public boolean equals(Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  /**
   * archived holds true before setOpen(true) is called and after it, so it is not where the value went.
   */
  public static class BooleanStoredInAnotherField {
    private boolean open;
    private boolean archived = true;
    private boolean locked;

    public void setOpen(boolean open) {
      this.locked = open;
    }
  }

  /**
   * second holds neither value, so either may be tested first. setSecond(true) writes true to first, which holds it
   * already, so no field changes to the value. setSecond(false) changes first to it.
   */
  public static class WritesAFieldThatMayHoldTheValue {
    private boolean first = true;
    private Boolean second;

    public void setSecond(Boolean second) {
      this.first = second;
    }
  }

  /**
   * As a type whose equals() asserts that it is compared with its own kind, in a test run with assertions on.
   */
  public static class BesideAFieldWhoseEqualsThrows {
    private final Object blind = new Object() {
      @Override
      public boolean equals(Object other) {
        throw new AssertionError("equals() asked about " + other);
      }

      @Override
      public int hashCode() {
        return 1;
      }
    };
    private String city;

    public void setCity(String city) {
    }
  }

  /**
   * Keeps true on the instance that holds it, and on a fresh one, which is given the second value as well.
   */
  public static class NeverStoresFalse {
    private boolean open = true;

    public void setOpen(boolean open) {
      if (open)
        this.open = true;
    }
  }

  /**
   * setBox(..) changes the Box the field holds and keeps it: the field holds the same object before and after.
   */
  public static class ChangesItsFieldsObject {
    private Box box = new Box();

    public void setBox(Box box) {
      this.box.content = box.content + "!";
    }
  }

  public static class Box {
    private String content;
  }

  public static class NamedAfterItsField {
    private String street;
    private String city;

    public void city(String city) {
      this.street = city;
    }
  }

  public static class WitherThatDropsItsValue {
    private String city;

    public WitherThatDropsItsValue setCity(String city) {
      return new WitherThatDropsItsValue();
    }
  }
}
