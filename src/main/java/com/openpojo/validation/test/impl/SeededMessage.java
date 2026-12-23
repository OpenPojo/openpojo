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

import com.openpojo.random.RandomSource;
import com.openpojo.validation.internal.ViolationReport;

/**
 * Failure messages of the testers that use random values end with the seed that repeats those values.
 */
final class SeededMessage {

  static String of(String message) {
    return message + " (random values from " + ViolationReport.seedAsBuilderCall(RandomSource.getSeed()) + ")";
  }

  private SeededMessage() {
    throw new UnsupportedOperationException(SeededMessage.class.getName() + " should not be constructed!");
  }
}
