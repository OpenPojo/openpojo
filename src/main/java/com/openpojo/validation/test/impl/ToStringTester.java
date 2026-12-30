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

package com.openpojo.validation.test.impl;

import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomSource;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.internal.runtime.JavaTypes;
import com.openpojo.validation.internal.Affirm;
import com.openpojo.validation.internal.utils.IdentityHandlerStub;
import com.openpojo.validation.test.Tester;

/**
 * Tests that toString() hands off to BusinessIdentity.toString(Object): use it on classes that do. A record also
 * passes with the form Java generates, as Point[x=1, y=2]. The instance is a random value of the class, so a
 * RandomGenerator given for the class makes it.
 *
 * @author oshoukry
 */
public class ToStringTester implements Tester {

  public void run(PojoClass pojoClass) {
    RandomSource.reseed(pojoClass.getClazz());
    Object instance = RandomFactory.getRandomValue(pojoClass.getClazz());

    IdentityHandlerStub identityHandlerStub = new IdentityHandlerStub(instance);
    identityHandlerStub.setToStringReturn(RandomFactory.getRandomValue(String.class));

    IdentityFactory.registerIdentityHandler(identityHandlerStub);
    try {
      String toString = instance.toString();
      if (pojoClass.isRecord() && !identityHandlerStub.getToStringReturn().equals(toString)) {
        affirmRecordToString(pojoClass, instance, toString);
        return;
      }
      Affirm.affirmEquals(SeededMessage.of("Expected string mismatch"), identityHandlerStub.getToStringReturn(),
          toString);
    } finally {
      IdentityFactory.unregisterIdentityHandler(identityHandlerStub);
    }
  }

  /**
   * A record's toString, generated or written to match, names every component with its field value:
   * Point[x=1, y=2]. The generated form reads the fields, not the accessors, so a defensive copy is not expected here.
   */
  private static void affirmRecordToString(PojoClass pojoClass, Object instance, String toString) {
    String opening = pojoClass.getClazz().getSimpleName() + "[";
    Affirm.affirmTrue(SeededMessage.of("Record toString [" + toString + "] should read [" + opening + "...]"),
        toString.startsWith(opening) && toString.endsWith("]"));
    for (String component : JavaTypes.getRecordComponentNames(pojoClass.getClazz())) {
      String expected = component + "=" + valueOf(pojoClass, component, instance);
      Affirm.affirmTrue(SeededMessage.of("Record toString [" + toString + "] should contain [" + expected + "]"),
          containsComponent(toString, expected));
    }
  }

  /**
   * @return true when expected appears as a whole component, opened by "[" or ", " and closed by "," or "]", so
   * active=true is not found inside inactive=true.
   */
  private static boolean containsComponent(String toString, String expected) {
    for (int at = toString.indexOf(expected); at >= 0; at = toString.indexOf(expected, at + 1)) {
      boolean opened = toString.startsWith("[", at - 1) || toString.startsWith(", ", at - 2);
      int end = at + expected.length();
      boolean closed = toString.startsWith(",", end) || toString.startsWith("]", end);
      if (opened && closed)
        return true;
    }
    return false;
  }

  private static String valueOf(PojoClass pojoClass, String component, Object instance) {
    for (PojoField field : pojoClass.getPojoFields())
      if (field.getName().equals(component))
        return String.valueOf(field.get(instance));
    throw new IllegalStateException("No field for record component [" + component + "] in " + pojoClass);
  }
}
