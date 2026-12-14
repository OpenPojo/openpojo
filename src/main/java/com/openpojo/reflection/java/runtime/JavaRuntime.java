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

package com.openpojo.reflection.java.runtime;

import java.util.List;

import com.openpojo.reflection.java.version.VersionParser;

/**
 * Facts about the running JVM.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class JavaRuntime {
  private static final int FEATURE_VERSION = parseFeatureVersion(System.getProperty("java.specification.version"));

  private JavaRuntime() {
    throw new UnsupportedOperationException(JavaRuntime.class.getName() + " should not be constructed!");
  }

  /**
   * @return the feature release of the running JVM: 8 for Java 8 ("1.8"), 21 for Java 21.
   */
  public static int featureVersion() {
    return FEATURE_VERSION;
  }

  static int parseFeatureVersion(String specificationVersion) {
    List<Integer> parts = VersionParser.getVersionParts(specificationVersion);
    if (parts.isEmpty())
      return 8;
    int first = parts.get(0);
    if (first == 1 && parts.size() > 1)
      return parts.get(1);
    return first;
  }
}
