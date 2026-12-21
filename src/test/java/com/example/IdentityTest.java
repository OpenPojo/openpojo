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

package com.example;

import java.util.HashSet;
import java.util.Set;

import com.example.identity.Contact;
import com.example.identity.Person;
import com.openpojo.business.exception.BusinessException;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.BusinessKeyMustExistRule;
import com.openpojo.validation.test.impl.BusinessIdentityTester;
import com.openpojo.validation.test.impl.EqualsAndHashCodeTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * The samples of docs/pages/identity.md.
 */
public class IdentityTest {
  @Test
  public void equalByKeysOnly() {
    // --8<-- [start:use]
    Person ada = new Person("123", "Lovelace", "555-0100");
    Person sameAda = new Person("123", "LOVELACE", null);

    Assert.assertEquals(ada, sameAda);
    Assert.assertEquals(ada.hashCode(), sameAda.hashCode());

    Set<Person> people = new HashSet<>();
    people.add(ada);
    Assert.assertTrue(people.contains(sameAda));
    // --8<-- [end:use]
    Assert.assertNotEquals(ada, new Person("124", "Lovelace", "555-0100"));
  }

  @Test
  public void aNullRequiredKeyThrows() {
    try {
      // --8<-- [start:incomplete]
      new Person(null, "Lovelace", "555-0100").hashCode(); // throws BusinessException
      // --8<-- [end:incomplete]
    } catch (BusinessException expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().startsWith("Field required and can't be null ["));
      return;
    }
    Assert.fail("a null required key was accepted");
  }

  @Test
  public void oneOfTheCompositeKeysIsEnough() {
    Contact byEmail = new Contact("ada@example.com", null, null);
    Assert.assertEquals(byEmail, new Contact("ada@example.com", null, null));
    Assert.assertNotEquals(byEmail, new Contact("ada@example.com", "555-0100", null));
    Assert.assertNotEquals(byEmail, new Contact("ada@example.com", null, "12"));
    try {
      new Contact(null, null, "12").hashCode();
    } catch (BusinessException expected) {
      return;
    }
    Assert.fail("a composite group with no value was accepted");
  }

  @Test
  public void aSubclassInstanceIsNeverEqual() {
    Person ada = new Person("123", "Lovelace", null);
    Assert.assertNotEquals(ada, new Person("123", "Lovelace", null) { });
    Assert.assertNotEquals(ada, null);
  }

  @Test
  public void toStringShowsEveryField() {
    String text = new Person("123", "Lovelace", "555-0100").toString();
    System.out.println("person.toString(): " + text);
    Assert.assertTrue(text, text.contains("phone=555-0100"));
  }

  // --8<-- [start:test]
  @Test
  public void identityIsDefined() {
    ValidatorBuilder.create()
        .with(new BusinessKeyMustExistRule())  // every class has a key that can't be missing
        .with(new BusinessIdentityTester())    // equals and hashCode call BusinessIdentity
        .with(new EqualsAndHashCodeTester())   // and behave: logs which fields take part
        .build()
        .validate("com.example.identity", new FilterPackageInfo());
  }
  // --8<-- [end:test]
}
