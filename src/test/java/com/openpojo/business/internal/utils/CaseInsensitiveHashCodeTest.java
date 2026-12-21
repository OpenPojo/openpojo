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

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;
import org.junit.Assert;
import org.junit.Test;

/**
 * Two objects equal by a case-insensitive business key have the same hash code, whatever the default locale.
 */
public class CaseInsensitiveHashCodeTest {
  private static final Locale TURKISH = new Locale("tr", "TR");

  @Test
  public void asciiKeysAreFoundInAnyLocale() {
    assertFoundInEveryLocale("TITLE", "title");
    assertFoundInEveryLocale("Title", "tITLE");
  }

  @Test
  public void lettersWhoseLowerCaseDependsOnTheLocaleOrTheirNeighboursAreFound() {
    String capitals = "\u039F\u03A3"; // Greek capitals, ending in a sigma
    assertFoundInEveryLocale(capitals, "\u03BF\u03C3"); // small sigma
    assertFoundInEveryLocale(capitals, "\u03BF\u03C2"); // final small sigma
    assertFoundInEveryLocale("T\u0130TLE", "title"); // capital I with a dot
    assertFoundInEveryLocale("t\u0131tle", "TITLE"); // small I without a dot
  }

  @Test
  public void characterKeysAreFound() {
    assertFoundInEveryLocale('I', 'i');
    assertFoundInEveryLocale('\u03C2', '\u03C3');
  }

  @Test
  public void arrayKeysAreFound() {
    assertFoundInEveryLocale(new String[] { "ID", null }, new String[] { "id", null });
    assertFoundInEveryLocale(new char[] { 'I', 'D' }, new char[] { 'i', 'd' });
  }

  @Test
  public void everyCharacterHashesAsTheOnesItEqualsIgnoringCase() {
    for (int codePoint = 0; codePoint <= Character.MAX_CODE_POINT; codePoint++) {
      assertHashesAlikeWhenEqual(codePoint, Character.toUpperCase(codePoint));
      assertHashesAlikeWhenEqual(codePoint, Character.toLowerCase(codePoint));
      assertHashesAlikeWhenEqual(codePoint, Character.toTitleCase(codePoint));
    }
  }

  @Test
  public void everyCharacterHashesAsItsFoldedSelf() {
    for (int codePoint = 0; codePoint <= Character.MAX_CODE_POINT; codePoint++) {
      int folded = Character.toLowerCase(Character.toUpperCase(codePoint));
      if (hashOf(string(codePoint)) != string(folded).hashCode())
        Assert.fail(String.format("U+%04X does not hash as U+%04X", codePoint, folded));
    }
  }

  @Test
  public void supplementaryLettersHashAlikeEvenWhereTheJdkFindsThemDifferent() {
    // Deseret long I: equalsIgnoreCase finds the two equal on newer JDKs only.
    Assert.assertEquals(hashOf(string(0x10428)), hashOf(string(0x10400)));
  }

  @Test
  public void hashIsThatOfTheLowerCaseText() {
    Assert.assertEquals("hello, world 42".hashCode(), hashOf("Hello, WORLD 42"));
    Assert.assertEquals("".hashCode(), hashOf(""));
    Assert.assertEquals(string(0x10428).hashCode(), hashOf(string(0x10400)));
  }

  @Test
  public void hashOfATextWithASupplementaryLetterIsThatOfItsLowerCase() {
    Assert.assertEquals(("ab" + string(0x10428) + "cd").hashCode(), hashOf("AB" + string(0x10400) + "CD"));
  }

  private static void assertHashesAlikeWhenEqual(int first, int second) {
    if (first == second)
      return;

    String one = string(first);
    String other = string(second);
    if (one.equalsIgnoreCase(other) && hashOf(one) != hashOf(other))
      Assert.fail(String.format("U+%04X and U+%04X are equal ignoring case, but hash differently", first, second));
  }

  private static void assertFoundInEveryLocale(Object stored, Object lookedUp) {
    assertFound(Locale.ENGLISH, stored, lookedUp);
    assertFound(TURKISH, stored, lookedUp);
  }

  private static void assertFound(Locale locale, Object stored, Object lookedUp) {
    Locale defaultLocale = Locale.getDefault();
    Locale displayLocale = Locale.getDefault(Locale.Category.DISPLAY);
    Locale formatLocale = Locale.getDefault(Locale.Category.FORMAT);
    try {
      Locale.setDefault(locale);
      Keyed first = new Keyed(stored);
      Keyed second = new Keyed(lookedUp);
      Set<Keyed> set = new HashSet<Keyed>(Collections.singleton(first));

      Assert.assertEquals("Equal in " + locale, first, second);
      Assert.assertEquals("Hash code in " + locale, first.hashCode(), second.hashCode());
      Assert.assertTrue("Found in a HashSet in " + locale, set.contains(second));
    } finally {
      Locale.setDefault(defaultLocale); // sets the other two as well
      Locale.setDefault(Locale.Category.DISPLAY, displayLocale);
      Locale.setDefault(Locale.Category.FORMAT, formatLocale);
    }
  }

  /** A key's hash code on its own, without the class's other keys mixed in. */
  private static int hashOf(String key) {
    return new Keyed(key).hashCode() - new Keyed(null).hashCode();
  }

  private static String string(int codePoint) {
    return new String(Character.toChars(codePoint));
  }

  private static class Keyed {
    @BusinessKey(caseSensitive = false, required = false)
    private final Object key;

    Keyed(Object key) {
      this.key = key;
    }

    @Override
    public boolean equals(Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }
}
