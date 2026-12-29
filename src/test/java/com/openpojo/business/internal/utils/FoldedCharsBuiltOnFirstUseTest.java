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

import java.net.URL;
import java.net.URLClassLoader;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;
import org.junit.Assert;
import org.junit.Test;

/**
 * The table of folded chars is built when the first case-insensitive text is hashed, not by a JVM's first
 * {@code BusinessIdentity} call (#317).
 * <br>
 * Other tests hash case-insensitive keys and a class cannot be un-initialised, so OpenPojo runs here in a class loader
 * of its own, which can say whether it has loaded the class that holds the table: a class that is not loaded has not
 * been initialised, so its table has not been built.
 */
public class FoldedCharsBuiltOnFirstUseTest {
  private static final String UTILS = BusinessIdentityUtils.class.getName();
  private static final String TABLE_HOLDER = UTILS + "$Folded";

  @Test
  public void onlyHashingACaseInsensitiveTextBuildsTheTable() throws Exception {
    OpenPojoOfItsOwn loader = new OpenPojoOfItsOwn();
    try {
      Class<?> calls = loader.loadClass(Calls.class.getName());

      calls.getMethod("makeTheCallsThatLookNoCharUp").invoke(null);
      Assert.assertTrue("The calls should have run this loader's own " + UTILS, loader.hasLoaded(UTILS));
      Assert.assertFalse("No char was looked up, yet the table's class was loaded: " + TABLE_HOLDER,
          loader.hasLoaded(TABLE_HOLDER));

      calls.getMethod("hashACaseInsensitiveText").invoke(null);
      Assert.assertTrue("Hashing a case-insensitive text should load the table's class: " + TABLE_HOLDER,
          loader.hasLoaded(TABLE_HOLDER));
    } finally {
      loader.close();
    }
  }

  /**
   * Sees OpenPojo, the test classes and the JDK, and loads its own copy of each class of the first two.
   */
  private static final class OpenPojoOfItsOwn extends URLClassLoader {
    private OpenPojoOfItsOwn() {
      super(new URL[] { locationOf(BusinessIdentity.class), locationOf(FoldedCharsBuiltOnFirstUseTest.class) },
          ClassLoader.getSystemClassLoader().getParent());
    }

    private boolean hasLoaded(String className) {
      return findLoadedClass(className) != null;
    }

    private static URL locationOf(Class<?> type) {
      return type.getProtectionDomain().getCodeSource().getLocation();
    }
  }

  /**
   * What the test has the loader's own copy of OpenPojo do. A call that answers wrongly throws, naming itself.
   */
  public static final class Calls {
    private static final String DESERET_CAPITAL = new String(Character.toChars(0x10400));
    private static final String DESERET_SMALL = new String(Character.toChars(0x10428));

    private Calls() {
    }

    /**
     * Comparing either kind of key, hashing a case-sensitive key, and hashing a case-insensitive key that holds no
     * text or a text that starts with a letter outside the Basic Multilingual Plane, which is folded another way.
     */
    public static void makeTheCallsThatLookNoCharUp() {
      CaseSensitive sensitive = new CaseSensitive("Key");
      expect("equal case-sensitive keys to be equal", sensitive.equals(new CaseSensitive("Key")));
      expect("equal case-sensitive keys to hash alike", sensitive.hashCode() == new CaseSensitive("Key").hashCode());
      expect("texts that differ only in case to be equal",
          new CaseInsensitive("KEY").equals(new CaseInsensitive("key")));
      expect("a case-insensitive number to hash the same twice",
          new CaseInsensitive(7).hashCode() == new CaseInsensitive(7).hashCode());
      expect("a capital and its small letter outside the Basic Multilingual Plane to hash alike",
          new CaseInsensitive(DESERET_CAPITAL).hashCode() == new CaseInsensitive(DESERET_SMALL).hashCode());
    }

    public static void hashACaseInsensitiveText() {
      expect("texts that differ only in case to hash alike",
          new CaseInsensitive("KEY").hashCode() == new CaseInsensitive("key").hashCode());
    }

    private static void expect(String what, boolean answer) {
      if (!answer)
        throw new IllegalStateException("Expected " + what);
    }
  }

  private static final class CaseSensitive {
    @BusinessKey
    private final String key;

    private CaseSensitive(String key) {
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

  private static final class CaseInsensitive {
    @BusinessKey(caseSensitive = false)
    private final Object key;

    private CaseInsensitive(Object key) {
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
