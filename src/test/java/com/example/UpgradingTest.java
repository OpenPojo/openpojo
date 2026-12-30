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

package com.example;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.example.tutorial.shop.Customer;
import com.example.upgrading.Kit;
import com.example.upgrading.PartNumber;
import com.example.upgrading.PartNumberGenerator;
import com.example.upgrading.Shelf;
import com.example.upgrading.shapes.Circle;
import com.example.upgrading.shapes.Shape;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.filters.FilterChain;
import com.openpojo.reflection.filters.FilterNonConcrete;
import com.openpojo.reflection.filters.FilterPackageInfo;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * The samples of docs/pages/guides/upgrading.md.
 */
public class UpgradingTest {
  private final Validator validator = ValidatorBuilder.create().with(new GetterTester()).build();

  @Test
  public void leaveAbstractClassesOut() {
    // --8<-- [start:concrete]
    validator.validate("com.example.upgrading.shapes", new FilterPackageInfo(), new FilterNonConcrete());
    // --8<-- [end:concrete]
    Assert.assertEquals(Arrays.asList(Circle.class), classesOf(new FilterPackageInfo(), new FilterNonConcrete()));
    Assert.assertTrue(classesOf(new FilterPackageInfo()).contains(Shape.class));
  }

  @Test
  public void stopAtTheFirstViolation() {
    // --8<-- [start:first]
    Validator validator = ValidatorBuilder.create()
        .with(new GetterMustExistRule())
        .with(new GetterTester())
        .stopAtFirstViolation()
        .build();
    // --8<-- [end:first]
    validator.validate("com.example.tutorial.shop", new FilterPackageInfo());
  }

  @Test
  public void aMethodNamedAfterAFieldIsTakenAsItsGetter() {
    try {
      validator.validate(PojoClassFactory.getPojoClass(Shelf.class));
    } catch (AssertionError expected) {
      Assert.assertTrue(expected.getMessage(),
          expected.getMessage().contains("[size()] is named after the field, so it was taken as its getter"));
      return;
    }
    Assert.fail("Shelf passed, but its size() does not return the field size");
  }

  @Test
  public void leaveAFieldOut() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Shelf.class);
    // --8<-- [start:accessors]
    Validator byBytecode = ValidatorBuilder.create()
        .with(new GetterTester())
        .withAccessorsCheckedByBytecode() // passes over a size() that never reads the field size; needs ASM 9
        .build();

    Validator withoutSize = ValidatorBuilder.create()
        .with(new GetterTester("size")) // leaves the field out
        .build();
    // --8<-- [end:accessors]
    byBytecode.validate(pojoClass);
    withoutSize.validate(pojoClass);
  }

  @Test
  public void aFinalBusinessKeyNoConstructorSetsFromRandomValuesFailsWithInstructions() {
    try {
      validator.validate(PojoClassFactory.getPojoClass(Kit.class));
    } catch (ReflectionException expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().contains("OpenPojo cannot make a ["
          + PartNumber.class.getName() + "] with its business keys set"));
      return;
    }
    Assert.fail("Kit passed, but no PartNumber with its key can be made from random values");
  }

  @Test
  public void aGeneratorForATypeWithAFinalBusinessKey() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Kit.class);
    // --8<-- [start:key]
    ValidatorBuilder.create()
        .with(new GetterTester(), new SetterTester())
        .withRandomGenerator(new PartNumberGenerator())
        .build()
        .validate(pojoClass);
    // --8<-- [end:key]
  }

  private static List<Class<?>> classesOf(PojoClassFilter... filters) {
    List<Class<?>> classes = new ArrayList<Class<?>>();
    String shapes = "com.example.upgrading.shapes";
    for (PojoClass pojoClass : PojoClassFactory.getPojoClasses(shapes, new FilterChain(filters)))
      classes.add(pojoClass.getClazz());
    return classes;
  }

  @Test
  public void tryOtherRandomValues() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(Customer.class);
    // --8<-- [start:seeds]
    for (long seed = 1; seed <= 5; seed++)
      ValidatorBuilder.create()
          .with(new GetterTester(), new SetterTester())
          .withSeed(seed)
          .build()
          .validate(pojoClass);
    // --8<-- [end:seeds]
  }
}
