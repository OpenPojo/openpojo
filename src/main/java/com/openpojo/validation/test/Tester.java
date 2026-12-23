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

package com.openpojo.validation.test;

import com.openpojo.reflection.PojoClass;
import com.openpojo.validation.Violations;

/**
 * This interface is to be implemented by all testers that will check for behavioural concerns on a Pojo.
 * <br>
 * The validator restarts {@link com.openpojo.random.RandomSource} from its seed and the name of the class before each
 * tester, so a tester's random values do not depend on what ran before it. OpenPojo's testers also do so when called
 * directly, from the seed of the thread that calls them; a tester of your own that draws random values and is called
 * directly calls {@code RandomSource.reseed(pojoClass.getClazz())} first, to draw the values it draws in a validator
 * built with that seed.
 *
 * @author oshoukry
 */
public interface Tester {
  /**
   * This method starts the test, and has no return value.
   * Every test should perform its own "Affirm"ions and fail accordingly.
   *
   * @param pojoClass
   *     The PojoClass being tested.
   */
  void run(PojoClass pojoClass);

  /**
   * Run the test, reporting each violation to {@code violations}; the validator calls this method. The default calls
   * {@link #run(PojoClass)}, so a tester that implements only that still works and reports its first violation. A
   * tester that can find several overrides this method and implements {@link #run(PojoClass)} as
   * {@code Violations.run(this, pojoClass)}.
   *
   * @param pojoClass
   *     The PojoClass being tested.
   * @param violations
   *     Where to report each violation.
   */
  default void run(PojoClass pojoClass, Violations violations) {
    run(pojoClass);
  }
}
