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

package com.openpojo.java17.sample;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandles;

/**
 * Defines hidden classes (JEP 371) for tests. A hidden class cannot be found by name, so class-path scanning never
 * sees one; it only reaches OpenPojo when a test passes its Class object in.
 */
public final class HiddenClasses {

  private HiddenClasses() {
    throw new UnsupportedOperationException(HiddenClasses.class.getName() + " should not be constructed!");
  }

  /**
   * @return a new hidden class defined from the bytes of {@link AHiddenClassTemplate}.
   */
  public static Class<?> defineHiddenPojo() {
    String resource = AHiddenClassTemplate.class.getSimpleName() + ".class";
    try (InputStream in = AHiddenClassTemplate.class.getResourceAsStream(resource)) {
      if (in == null)
        throw new IllegalStateException("Missing class bytes for " + resource);
      byte[] bytes = in.readAllBytes();
      return MethodHandles.lookup().defineHiddenClass(bytes, true).lookupClass();
    } catch (IOException | IllegalAccessException e) {
      throw new IllegalStateException("Could not define a hidden class from " + resource, e);
    }
  }
}
