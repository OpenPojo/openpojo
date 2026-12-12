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

package com.openpojo.reflection.java.packageloader.env;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.java.Java;
import com.openpojo.reflection.java.packageloader.reader.JarFileReader;
import com.openpojo.reflection.java.packageloader.utils.Helper;

/**
 * Lists the classes OpenPojo can find without a class loader resource: the jars on the class path and, for the default
 * instance on Java 9+, the runtime image (jrt:/), which replaced rt.jar.
 *
 * @author oshoukry
 */
public class JavaClassPathClassLoader {
  private static final String DEFAULT_CLASS_PATH_PROPERTY_NAMES[] = {
      "java.library.path", "java.class.path", "java.ext.dirs", "sun.boot.class.path"
  };

  private static final JavaClassPathClassLoader INSTANCE = new JavaClassPathClassLoader();

  private final Set<String> classPathPropertyNames = new HashSet<String>();
  private final Set<String> classNames = new HashSet<String>();
  private final boolean includeRuntimeImage;

  private JavaClassPathClassLoader(boolean includeRuntimeImage, String... propertyNames) {
    this.includeRuntimeImage = includeRuntimeImage;
    classPathPropertyNames.addAll(Arrays.asList(propertyNames));
    loadClassNames();
  }

  private JavaClassPathClassLoader() {
    this(true, DEFAULT_CLASS_PATH_PROPERTY_NAMES);
  }

  public static JavaClassPathClassLoader getInstance() {
    return INSTANCE;
  }

  /**
   * @param propertyNames the system properties holding class paths to scan.
   * @return a loader for those class paths only, without the runtime image.
   */
  public static JavaClassPathClassLoader getInstance(String... propertyNames) {
    return new JavaClassPathClassLoader(false, propertyNames);
  }

  public Set<Type> getTypesInPackage(String packageName) {
    Set<Type> types = Helper.loadClassesFromGivenPackage(classNames, packageName);
    if (includeRuntimeImage && packageName != null)
      types.addAll(Helper.loadClassesFromGivenPackage(RuntimeImage.getInstance().getClassNames(packageName), packageName));
    return types;
  }

  public Set<String> getClassPathKeys() {
    return Collections.unmodifiableSet(classPathPropertyNames);
  }

  /**
   * @return every class name found. On Java 9+ this reads the whole runtime image, about 25,000 classes.
   */
  public Set<String> getClassNames() {
    if (!includeRuntimeImage)
      return Collections.unmodifiableSet(classNames);
    Set<String> all = new HashSet<String>(classNames);
    all.addAll(RuntimeImage.getInstance().getAllClassNames());
    return Collections.unmodifiableSet(all);
  }

  private void loadClassNames() {
    for (String name : classPathPropertyNames) {
      String envProperty = System.getProperty(name);
      if (envProperty != null) {
        String[] entries = envProperty.split(Java.CLASSPATH_DELIMITER);
        for (String entry : entries) {
          LoggerFactory.getLogger(this.getClass()).info("Loading classes from: {0}", entry);

          JarFileReader jarFileReader = JarFileReader.getInstance(entry);
          if (jarFileReader.isValid())
            classNames.addAll(jarFileReader.getClassNames());
          else
            LoggerFactory.getLogger(this.getClass()).warn("Failed to load entries from: [{0}]", entry);
        }
      } else
        LoggerFactory.getLogger(this.getClass()).warn("Failed to get value for environment variable: [{0}]", name);
    }
  }

  public boolean hasPackage(String packageName) {
    String prefix = packageName + Java.PACKAGE_DELIMITER;
    for (String entry : classNames)
      if (entry.startsWith(prefix))
        return true;
    if (includeRuntimeImage)
      for (String runtimePackage : RuntimeImage.getInstance().getPackageNames())
        if (runtimePackage.equals(packageName) || runtimePackage.startsWith(prefix))
          return true;
    return false;
  }

  public Set<String> getSubPackagesFor(String packageName) {
    Set<String> subPackages = Helper.getSubPackagesOfPackage(classNames, packageName);
    if (includeRuntimeImage)
      for (String runtimePackage : RuntimeImage.getInstance().getPackageNames()) {
        String subPackage = Helper.getDirectSubPackageName(packageName, runtimePackage);
        if (subPackage != null)
          subPackages.add(subPackage);
      }
    return subPackages;
  }
}