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
package com.example.upgrading;

// --8<-- [start:class]
import java.util.Collection;
import java.util.Collections;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

public class PartNumberGenerator implements RandomGenerator {
  @Override
  public Collection<Class<?>> getTypes() {
    return Collections.<Class<?>>singletonList(PartNumber.class);
  }

  @Override
  public Object doGenerate(Class<?> type) {
    return new PartNumber("PN-" + (1000 + RandomSource.getRandom().nextInt(9000))); // through the constructor
  }
}
// --8<-- [end:class]
