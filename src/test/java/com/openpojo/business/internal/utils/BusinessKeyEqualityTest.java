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

package com.openpojo.business.internal.utils;

import java.util.concurrent.TimeUnit;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;
import org.junit.Assert;
import org.junit.Test;

/**
 * Business keys holding values of different kinds, null among them, are different, whichever object is asked.
 */
public class BusinessKeyEqualityTest {

  @Test
  public void textInAnArrayDiffersFromNull() {
    assertDifferent(new String[] { "ID" }, new String[] { null });
    assertDifferent(new String[] { "ID", "name" }, new String[] { "ID", null });
    assertDifferent(new Character[] { 'I' }, new Character[] { null });
    assertDifferent(new String[] { "null" }, new String[] { null });
  }

  @Test
  public void arrayInAnArrayDiffersFromNull() {
    assertDifferent(new String[][] { { "ID" } }, new String[][] { null });
    assertDifferent(new String[][] { {} }, new String[][] { null });
    assertDifferent(new int[][] { { 1 } }, new int[][] { null });
  }

  @Test
  public void arrayDiffersFromAValueThatIsNotOne() {
    assertDifferent(new String[] { "ID" }, "ID");
    assertDifferent(new int[] { 1 }, 1);
    assertDifferent(new Object[] { new String[] { "ID" } }, new Object[] { "ID" });
  }

  @Test
  public void textDiffersFromAValueThatOnlyPrintsAsIt() {
    assertDifferent("5", 5);
    assertDifferent("SECONDS", TimeUnit.SECONDS);
    assertDifferent('5', 5);
  }

  @Test
  public void nullsInTheSamePlaceAreEqual() {
    assertEqual(new String[] { "ID", null }, new String[] { "id", null });
    assertEqual(new String[][] { null, { "ID" } }, new String[][] { null, { "id" } });
  }

  @Test
  public void textOfAnyTypeIsEqualIgnoringCase() {
    assertEqual("ID", new StringBuilder("id"));
    assertEqual("I", 'i');
    assertEqual(new char[] { 'I' }, new String[] { "i" });
  }

  private static void assertDifferent(Object one, Object other) {
    assertBothWays(false, new IgnoringCase(one), new IgnoringCase(other));
    assertBothWays(false, new CaseSensitive(one), new CaseSensitive(other));
  }

  private static void assertEqual(Object one, Object other) {
    assertBothWays(true, new IgnoringCase(one), new IgnoringCase(other));
    Assert.assertEquals(BusinessIdentity.getHashCode(new IgnoringCase(one)),
        BusinessIdentity.getHashCode(new IgnoringCase(other)));
  }

  private static void assertBothWays(boolean expected, Object one, Object other) {
    Assert.assertEquals("one to the other", expected, BusinessIdentity.areEqual(one, other));
    Assert.assertEquals("the other to the one", expected, BusinessIdentity.areEqual(other, one));
  }

  private static class IgnoringCase {
    @BusinessKey(caseSensitive = false)
    private final Object key;

    IgnoringCase(Object key) {
      this.key = key;
    }
  }

  private static class CaseSensitive {
    @BusinessKey
    private final Object key;

    CaseSensitive(Object key) {
      this.key = key;
    }
  }
}
