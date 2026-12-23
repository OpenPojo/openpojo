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

import com.openpojo.random.sampleclasses.AClassWithManyKindsOfFields;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;

/**
 * Validates {@link AClassWithManyKindsOfFields} with a tester that prints the seed of its validator and a random value
 * for every field, one per line, for {@link RandomSourceAcrossJvmsTest} to compare between JVMs. The validator is built
 * with the seed given as the first argument, or without one.
 */
public final class RandomValuesProbe {
  static final String SEED_LINE = "seed ";

  static final String VALUE_LINE = "value ";

  public static void main(String[] args) {
    ValidatorBuilder builder = ValidatorBuilder.create().with(new Tester() {
      public void run(PojoClass pojoClass) {
        System.out.println(SEED_LINE + RandomSource.getSeed());
        for (PojoField field : pojoClass.getPojoFields()) {
          Object value = RandomFactory.getRandomValue(field);
          System.out.println(VALUE_LINE + field.getName() + "=" + Arrays.deepToString(new Object[] { value }));
        }
      }
    });
    if (args.length > 0)
      builder.withSeed(Long.parseLong(args[0]));
    builder.build().validate(PojoClassFactory.getPojoClass(AClassWithManyKindsOfFields.class));
  }

  private RandomValuesProbe() {
  }
}
