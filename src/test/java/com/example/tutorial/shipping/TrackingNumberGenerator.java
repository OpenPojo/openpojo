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
package com.example.tutorial.shipping;

// --8<-- [start:class]
import java.util.Collection;
import java.util.Collections;
import java.util.Random;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

public class TrackingNumberGenerator implements RandomGenerator {
  @Override
  public Collection<Class<?>> getTypes() {
    return Collections.<Class<?>>singletonList(TrackingNumber.class);
  }

  @Override
  public Object doGenerate(Class<?> type) {
    Random random = RandomSource.getRandom(); // OpenPojo's seeded source, so a seed repeats the value
    StringBuilder value = new StringBuilder();
    value.append(letter(random)).append(letter(random));
    for (int i = 0; i < 9; i++)
      value.append(random.nextInt(10));
    value.append(letter(random)).append(letter(random));
    return new TrackingNumber(value.toString());
  }

  private static char letter(Random random) {
    return (char) ('A' + random.nextInt(26));
  }
}
// --8<-- [end:class]
