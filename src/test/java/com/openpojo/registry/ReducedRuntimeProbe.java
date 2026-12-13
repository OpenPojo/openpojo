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

package com.openpojo.registry;

import com.openpojo.random.RandomFactory;

/**
 * Started in its own JVM by {@link ReducedRuntimeTest} with some JDK modules left out: generates a value for every
 * type the default service registers, and exits non-zero on the first failure.
 */
public final class ReducedRuntimeProbe {
  private ReducedRuntimeProbe() {
  }

  public static void main(String[] args) {
    for (Class<?> type : ServiceRegistrar.getInstance().getRandomGeneratorService().getRegisteredTypes()) {
      try {
        RandomFactory.getRandomValue(type);
      } catch (Throwable failure) {
        System.err.println("Failed to generate [" + type.getName() + "]: " + failure);
        failure.printStackTrace();
        System.exit(1);
      }
    }
    System.out.println("Generated every registered type");
  }
}
