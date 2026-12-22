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

import com.example.tutorial.shipping.Shipment;
import com.example.tutorial.shipping.TrackingNumberGenerator;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.rule.impl.GetterMustExistRule;
import com.openpojo.validation.rule.impl.SetterMustExistRule;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Test;

public class GeneratorTest {
  @Test
  public void randomTextIsNotATrackingNumber() {
    Validator validator = ValidatorBuilder.create().with(new GetterTester(), new SetterTester()).build();
    String message = Failures.of(validator, Shipment.class);
    System.out.println("tutorial/generator: " + message);
    Failures.assertContains(message, "[public com.example.tutorial.shipping.TrackingNumber(java.lang.String)] threw"
        + " java.lang.IllegalArgumentException: not a tracking number: ");
  }

  // --8<-- [start:test]
  @Test
  public void shippingIsWellFormed() {
    ValidatorBuilder.create()
        .with(new GetterMustExistRule(), new SetterMustExistRule())
        .with(new GetterTester(), new SetterTester())
        .withRandomGenerator(new TrackingNumberGenerator()) // how to make a TrackingNumber
        .build()
        .validate(PojoClassFactory.getPojoClass(Shipment.class));
  }
  // --8<-- [end:test]
}
