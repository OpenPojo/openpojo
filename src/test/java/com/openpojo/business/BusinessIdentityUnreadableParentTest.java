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

package com.openpojo.business;

import java.lang.reflect.Constructor;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.utils.unloadable.WithoutVendor;
import com.openpojo.utils.unloadable.identity.Child;
import com.openpojo.utils.unloadable.identity.MethodChild;
import com.openpojo.utils.unloadable.identity.MethodParent;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.Matchers.containsString;

/**
 * To compare and to hash, BusinessIdentity reads the fields of a class and of its parents, and nothing else of them
 * (#294). A parent with a method that names a type missing at run time has its business keys read all the same. A
 * parent with a field of such a type cannot have its fields read: its keys were left out without a word, so two
 * children that differed only in the parent's key were equal with equal hash codes; comparing or hashing them now
 * fails with what the JVM says.
 */
public class BusinessIdentityUnreadableParentTest {

  @Test
  public void aParentWhoseMethodNamesAMissingTypeKeepsItsBusinessKeys() throws Exception {
    Constructor<?> constructor = withoutVendor(MethodChild.class);
    Object tenantA = constructor.newInstance("tenant-A", 42);

    Assert.assertNotEquals(tenantA, constructor.newInstance("tenant-B", 42));
    Assert.assertNotEquals(tenantA, constructor.newInstance("tenant-A", 43));
    Assert.assertEquals(tenantA, constructor.newInstance("tenant-A", 42));
    Assert.assertEquals(tenantA.hashCode(), constructor.newInstance("tenant-A", 42).hashCode());
  }

  @Test
  public void aParentWithAFieldOfAMissingTypeFailsAreEqualOnEveryCall() throws Exception {
    Constructor<?> constructor = withoutVendor(Child.class);
    Object tenantA = constructor.newInstance("tenant-A", 42);
    Object tenantB = constructor.newInstance("tenant-B", 42);
    for (int call = 1; call <= 2; call++) {
      try {
        tenantA.equals(tenantB);
      } catch (NoClassDefFoundError expected) {
        Assert.assertThat(expected.getMessage(), containsString("vendor/Money"));
        continue;
      }
      Assert.fail("Call " + call + " compared the children without the parent's business key");
    }
  }

  @Test
  public void aParentWithAFieldOfAMissingTypeFailsGetHashCodeOnEveryCall() throws Exception {
    Object tenantA = withoutVendor(Child.class).newInstance("tenant-A", 42);
    for (int call = 1; call <= 2; call++) {
      try {
        tenantA.hashCode();
      } catch (NoClassDefFoundError expected) {
        Assert.assertThat(expected.getMessage(), containsString("vendor/Money"));
        continue;
      }
      Assert.fail("Call " + call + " hashed the child without the parent's business key");
    }
  }

  /**
   * toString shows every field of a class through its PojoClass, which a class with such a method does not have.
   */
  @Test
  public void toStringOfAClassWhoseMethodNamesAMissingTypeFailsNamingTheClass() throws Exception {
    Object parent = new WithoutVendor().loadClass(MethodParent.class.getName()).getConstructor(String.class)
        .newInstance("tenant-A");
    try {
      BusinessIdentity.toString(parent);
    } catch (ReflectionException expected) {
      Assert.assertThat(expected.getMessage(), containsString("[" + MethodParent.class.getName() + "]"));
      Assert.assertThat(expected.getMessage(), containsString("vendor/Money"));
      return;
    }
    Assert.fail("toString read a class whose methods cannot be read");
  }

  @Test
  public void toStringOfItsChildShowsTheChildsOwnFields() throws Exception {
    Object child = withoutVendor(MethodChild.class).newInstance("tenant-A", 42);
    Assert.assertThat(BusinessIdentity.toString(child), containsString("number=42"));
  }

  @Test
  public void withEveryTypePresentTheParentsKeyCounts() {
    Assert.assertNotEquals(new Child("tenant-A", 42), new Child("tenant-B", 42));
    Assert.assertEquals(new Child("tenant-A", 42), new Child("tenant-A", 42));
    Assert.assertEquals(new Child("tenant-A", 42).hashCode(), new Child("tenant-A", 42).hashCode());
    Assert.assertNotEquals(new MethodChild("tenant-A", 42), new MethodChild("tenant-B", 42));
  }

  private static Constructor<?> withoutVendor(Class<?> child) throws Exception {
    return new WithoutVendor().loadClass(child.getName()).getConstructor(String.class, int.class);
  }
}
