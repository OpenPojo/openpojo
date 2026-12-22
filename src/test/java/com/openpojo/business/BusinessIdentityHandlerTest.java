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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.exception.BusinessException;
import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.business.identity.IdentityHandler;
import com.openpojo.business.identity.impl.DefaultIdentityHandler;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Each registered handler is asked once per object whether it takes it, before any object is validated (#288). The
 * handler that takes an object validates it, and the first object's handler then hashes or compares, as before.
 */
public class BusinessIdentityHandlerTest {
  private final List<String> calls = new ArrayList<String>();
  private final RecordingHandler handler = new RecordingHandler();

  @Before
  public void register() {
    IdentityFactory.registerIdentityHandler(handler);
  }

  @After
  public void unregister() {
    IdentityFactory.unregisterIdentityHandler(handler);
  }

  @Test
  public void aHandledObjectIsValidatedThenHashedByItsHandler() {
    Assert.assertEquals(42, BusinessIdentity.getHashCode(new Keyed("handled")));
    assertCalls("handlerFor handled", "validate handled", "generateHashCode handled");
  }

  @Test
  public void handledObjectsAreValidatedThenComparedByTheFirstOnesHandler() {
    Assert.assertTrue("The handler said equal", BusinessIdentity.areEqual(new Keyed("handled"), new Keyed("handled2")));
    assertCalls("handlerFor handled", "handlerFor handled2", "validate handled", "validate handled2",
        "areEqual handled handled2");
  }

  @Test
  public void aHandledObjectComparedWithOneTheBuiltInHandlerTakesIsComparedByTheHandler() {
    Assert.assertTrue("The handler said equal", BusinessIdentity.areEqual(new Keyed("handled"), new Keyed("plain")));
    assertCalls("handlerFor handled", "handlerFor plain", "validate handled", "areEqual handled plain");
  }

  @Test
  public void anObjectTheBuiltInHandlerTakesComparedWithAHandledOneIsComparedByTheBuiltInHandler() {
    Assert.assertFalse("The built-in handler compared the names",
        BusinessIdentity.areEqual(new Keyed("plain"), new Keyed("handled")));
    assertCalls("handlerFor plain", "handlerFor handled", "validate handled");
  }

  @Test
  public void anInvalidFirstObjectIsReportedBeforeTheHandledSecondIsValidated() {
    try {
      BusinessIdentity.areEqual(new Keyed(null), new Keyed("handled"));
      Assert.fail("The first object has no name");
    } catch (BusinessException expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().startsWith("Field required and can't be null"));
    }
    assertCalls("handlerFor null", "handlerFor handled");
  }

  @Test
  public void anInvalidHandledFirstObjectIsReportedBeforeTheSecondIsValidated() {
    handler.refuse = true;
    try {
      BusinessIdentity.areEqual(new Keyed("handled"), new Keyed("handled2"));
      Assert.fail("The handler refused the first object");
    } catch (BusinessException expected) {
      Assert.assertEquals("refused handled", expected.getMessage());
    }
    assertCalls("handlerFor handled", "handlerFor handled2", "validate handled");
  }

  @Test
  public void objectsTheHandlerDoesNotTakeAreLookedUpOnceEach() {
    Assert.assertEquals(DefaultIdentityHandler.getInstance().generateHashCode(new Keyed("plain")),
        BusinessIdentity.getHashCode(new Keyed("plain")));
    assertCalls("handlerFor plain");

    calls.clear();
    Assert.assertTrue(BusinessIdentity.areEqual(new Keyed("plain"), new Keyed("PLAIN")));
    assertCalls("handlerFor plain", "handlerFor PLAIN");

    calls.clear();
    Assert.assertFalse(BusinessIdentity.areEqual(new Keyed("plain"), new Keyed("other")));
    assertCalls("handlerFor plain", "handlerFor other");
  }

  @Test
  public void objectsOfDifferentClassesAreNotEqualAndNotLookedUp() {
    Assert.assertFalse(BusinessIdentity.areEqual(new Keyed("handled"), "handled"));
    Assert.assertFalse(BusinessIdentity.areEqual(new Keyed(null), new Object()));
    Assert.assertFalse(BusinessIdentity.areEqual(null, new Keyed("handled")));
    Assert.assertFalse(BusinessIdentity.areEqual(new Keyed("handled"), null));
    Assert.assertFalse(BusinessIdentity.areEqual(null, null));
    assertCalls();
  }

  private void assertCalls(String... expected) {
    Assert.assertEquals(Arrays.asList(expected), calls);
  }

  /**
   * Takes the {@link Keyed} objects whose name starts with "handled", and records what it is asked.
   */
  private class RecordingHandler implements IdentityHandler {
    private boolean refuse;

    public boolean handlerFor(Object object) {
      if (!(object instanceof Keyed))
        return false;
      String name = ((Keyed) object).name;
      calls.add("handlerFor " + name);
      return name != null && name.startsWith("handled");
    }

    public void validate(Object object) {
      calls.add("validate " + name(object));
      if (refuse)
        throw BusinessException.getInstance("refused " + name(object));
    }

    public int generateHashCode(Object object) {
      calls.add("generateHashCode " + name(object));
      return 42;
    }

    public boolean areEqual(Object first, Object second) {
      calls.add("areEqual " + name(first) + " " + name(second));
      return true;
    }

    public String toString(Object object) {
      return name(object);
    }

    private String name(Object object) {
      return ((Keyed) object).name;
    }
  }

  private static class Keyed {
    @BusinessKey(caseSensitive = false)
    private final String name;

    Keyed(String name) {
      this.name = name;
    }
  }
}
