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

package com.openpojo.random;

import java.util.Arrays;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.JavaLogger;
import com.openpojo.random.sampleclasses.AClassWithManyKindsOfFields;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;

/**
 * Prints a random value for every field of {@link AClassWithManyKindsOfFields}, one per line, for
 * {@link RandomSourceAcrossJvmsTest} to compare between JVMs.
 */
public final class RandomValuesProbe {
  static final String VALUE_LINE = "value ";

  static final String JAVA_LOGGING = "java.util.logging";

  public static void main(String[] args) {
    if (args.length > 0 && args[0].equals(JAVA_LOGGING))
      LoggerFactory.setActiveLogger(JavaLogger.class);
    for (PojoField field : PojoClassFactory.getPojoClass(AClassWithManyKindsOfFields.class).getPojoFields()) {
      Object value = RandomFactory.getRandomValue(field);
      System.out.println(VALUE_LINE + field.getName() + "=" + Arrays.deepToString(new Object[] { value }));
    }
  }

  private RandomValuesProbe() {
  }
}
