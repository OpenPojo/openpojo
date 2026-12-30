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

package com.openpojo.validation.utils;

import org.junit.Assert;
import org.junit.Test;

/**
 * The deprecated stub answers as the one OpenPojo's testers use.
 */
@SuppressWarnings("deprecation")
public class IdentityHandlerStubTest {
  private final Object first = new Object();
  private final Object second = new Object();
  private final IdentityHandlerStub stub = new IdentityHandlerStub(first, null, second);

  @Test
  public void handlesOnlyTheInstancesItWasGiven() {
    Assert.assertTrue(stub.handlerFor(first));
    Assert.assertTrue(stub.handlerFor(second));
    Assert.assertFalse(stub.handlerFor(new Object()));
    Assert.assertFalse(stub.handlerFor(null));
  }

  @Test
  public void aStubGivenNoInstancesHandlesNone() {
    Assert.assertFalse(new IdentityHandlerStub((Object[]) null).handlerFor(first));
  }

  @Test
  public void validatesAnything() {
    stub.validate(null);
    stub.validate(first);
  }

  @Test
  public void answersEqualityAsItWasTold() {
    stub.setAreEqualReturn(Boolean.TRUE);
    Assert.assertEquals(Boolean.TRUE, stub.getAreEqualReturn());
    Assert.assertTrue(stub.areEqual(first, second));

    stub.setAreEqualReturn(Boolean.FALSE);
    Assert.assertEquals(Boolean.FALSE, stub.getAreEqualReturn());
    Assert.assertFalse(stub.areEqual(first, first));
  }

  @Test
  public void answersTheHashCodeItWasTold() {
    stub.setHashCodeReturn(42);
    Assert.assertEquals(Integer.valueOf(42), stub.getHashCodeReturn());
    Assert.assertEquals(42, stub.generateHashCode(first));
  }

  @Test
  public void answersTheTextItWasTold() {
    stub.setToStringReturn("a text");
    Assert.assertEquals("a text", stub.getToStringReturn());
    Assert.assertEquals("a text", stub.toString(first));
  }
}
