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
package com.example.tutorial;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import com.example.tutorial.catalog.Product;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.BusinessKeyMustExistRule;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.BusinessIdentityTester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.ToStringTester;
import org.junit.Assert;
import org.junit.Test;

public class IdentityTutorialTest {
  @Test
  public void productsWithTheSameSkuAreEqual() {
    // --8<-- [start:use]
    Product mug = new Product("MUG-01", "Mug", new BigDecimal("9.99"));
    Product sameMug = new Product("mug-01", "Coffee mug", new BigDecimal("8.99"));

    Assert.assertEquals(mug, sameMug); // same SKU, ignoring case: the same product

    Set<Product> cart = new HashSet<>();
    cart.add(mug);
    Assert.assertTrue(cart.contains(sameMug));
    // --8<-- [end:use]
    Assert.assertNotEquals(mug, new Product("MUG-02", "Mug", new BigDecimal("9.99")));
    String text = mug.toString();
    System.out.println("tutorial/identity: " + text);
    Failures.assertContains(text, "sku=MUG-01", "name=Mug", "price=9.99");
  }

  // --8<-- [start:test]
  @Test
  public void productIdentityIsSetUp() {
    ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new BusinessKeyMustExistRule())   // a key that must have a value
        .with(new GetterTester(), new SetterTester())
        .with(new BusinessIdentityTester())     // equals and hashCode call BusinessIdentity
        .with(new ToStringTester())             // toString calls BusinessIdentity
        .build()
        .validate("com.example.tutorial.catalog", new FilterPackageInfo());
  }
  // --8<-- [end:test]
}
