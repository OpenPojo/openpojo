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

package com.openpojo.business.identity.impl;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.exception.BusinessException;
import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.business.identity.IdentityHandler;
import org.junit.Assert;
import org.junit.Test;

/**
 * The deprecated handler answers as OpenPojo's built-in one.
 */
@SuppressWarnings("deprecation")
public class DefaultIdentityHandlerTest {
  private final IdentityHandler handler = DefaultIdentityHandler.getInstance();

  @Test
  public void isTheHandlerIdentityFactoryHolds() {
    Assert.assertSame(IdentityFactory.getIdentityHandler(new Object()), handler);
    Assert.assertSame(handler, DefaultIdentityHandler.getInstance());
  }

  @Test
  public void handlesAnyObject() {
    Assert.assertTrue(handler.handlerFor(new Object()));
    Assert.assertTrue(handler.handlerFor(null));
  }

  @Test
  public void comparesAndHashesByBusinessKey() {
    Assert.assertTrue(handler.areEqual(new Named("a"), new Named("a")));
    Assert.assertFalse(handler.areEqual(new Named("a"), new Named("b")));
    Assert.assertEquals(BusinessIdentity.getHashCode(new Named("a")), handler.generateHashCode(new Named("a")));
    Assert.assertNotEquals(handler.generateHashCode(new Named("a")), handler.generateHashCode(new Named("b")));
  }

  @Test
  public void printsAsBusinessIdentityDoes() {
    Named named = new Named("a");

    Assert.assertEquals(BusinessIdentity.toString(named), handler.toString(named));
  }

  @Test
  public void refusesAnObjectWhoseRequiredKeyIsMissing() {
    try {
      handler.validate(new Named(null));
    } catch (BusinessException missingKey) {
      return;
    }
    Assert.fail("a missing required business key passed validation");
  }

  @Test
  public void acceptsAnObjectWithItsRequiredKey() {
    handler.validate(new Named("a"));
  }

  private static class Named {
    @BusinessKey
    private final String name;

    private Named(String name) {
      this.name = name;
    }
  }
}
