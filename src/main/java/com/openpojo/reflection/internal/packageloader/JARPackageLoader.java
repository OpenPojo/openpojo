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

import com.openpojo.reflection.exception.ReflectionException;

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
   * @throws ReflectionException
   *     when the jar failed to read: finding no classes would let a validation pass without checking the ones in it.
   */
  @Override
  public Set<Type> getTypes() {
    return readJar().getTypesInPackage(packageName);
  }

  /**
   * @throws ReflectionException
   *     when the jar failed to read.
   */
  @Override
  public Set<String> getSubPackages() {
    return readJar().getSubPackagesOfPackage(packageName);
  }

  private JarFileReader readJar() {
    if (!jarFileReader.isValid())
      throw ReflectionException.getInstance("Failed to load entries from: [" + packageURL + "], "
          + jarFileReader.getFailure(), jarFileReader.getFailure());
    return jarFileReader;
  }
}
