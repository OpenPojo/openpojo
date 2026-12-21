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

package com.openpojo.random.internal.dynamic;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

import com.openpojo.random.RandomSource;
import com.openpojo.random.internal.dynamic.sampleclasses.ASimpleInterface;
import org.junit.Assert;
import org.junit.Test;

public class RandomReturnInvocationHandlerTest {

  @Test
  public void eachHandlerGivesItsProxyAHashCodeTheSeedRepeats() {
    RandomSource.reseed("a handler");
    Object first = proxyFor(RandomReturnInvocationHandler.getInstance());
    RandomSource.reseed("a handler");
    Object second = proxyFor(RandomReturnInvocationHandler.getInstance());

    Assert.assertEquals(first.hashCode(), second.hashCode());
    Assert.assertEquals(first.getClass().getName() + "@" + first.hashCode(), first.toString());
  }

  private static Object proxyFor(InvocationHandler handler) {
    return Proxy.newProxyInstance(ASimpleInterface.class.getClassLoader(), new Class<?>[] { ASimpleInterface.class },
        handler);
  }
}
