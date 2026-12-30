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

package com.openpojo.validation.internal.utils;

import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.business.identity.IdentityHandler;
import org.junit.Assert;
import org.junit.Test;

public class SameInstanceIdentityHandlerStubTest {

  /**
   * Two threads that test the same class register a stub each for the same value, as a Boolean or an enum constant.
   * Each must remove its own: removing whichever handler takes the value left the other's registered for good (#311).
   */
  @Test
  public void unregisterRemovesTheStubItIsCalledOnAndLeavesAnotherForTheSameValue() {
    final Object value = new Object();
    final IdentityHandler before = IdentityFactory.getIdentityHandler(value);
    final SameInstanceIdentityHandlerStub first = SameInstanceIdentityHandlerStub.registerFor(value);
    final SameInstanceIdentityHandlerStub second = SameInstanceIdentityHandlerStub.registerFor(value);
    try {
      Assert.assertSame(second, IdentityFactory.getIdentityHandler(value));

      first.unregister();
      Assert.assertSame(second, IdentityFactory.getIdentityHandler(value));
    } finally {
      second.unregister();
      first.unregister();
    }
    Assert.assertSame(before, IdentityFactory.getIdentityHandler(value));
  }
}
