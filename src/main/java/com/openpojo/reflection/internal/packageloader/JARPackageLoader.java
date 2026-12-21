/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.reflection.internal.packageloader;

import java.lang.reflect.Type;
import java.net.URL;
import java.util.Set;

/**
 * @author oshoukry
 */
public final class JARPackageLoader extends PackageLoader {
  private final JarFileReader jarFileReader;

  public JARPackageLoader(final URL packageURL, final String packageName) {
    super(packageURL, packageName);
    jarFileReader = JarFileReader.getInstance(packageURL);
  }

  /**
   * The warning is here, not in the constructor: {@link Package} makes a loader each time it is asked something, so one
   * scan of a package would repeat it.
   */
  @Override
  public Set<Type> getTypes() {
    if (!jarFileReader.isValid())
      logger.warn("Failed to load entries from: [{0}], {1}", packageURL, jarFileReader.getFailure().toString());
    return jarFileReader.getTypesInPackage(packageName);
  }

  @Override
  public Set<String> getSubPackages() {
    return jarFileReader.getSubPackagesOfPackage(packageName);
  }
}