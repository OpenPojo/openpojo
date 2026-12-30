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

package com.openpojo.reflection.internal.packageloader;

import java.io.IOException;
import java.net.URI;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.internal.runtime.Java;
import com.openpojo.reflection.internal.runtime.JavaRuntime;

/**
 * The classes of the Java runtime image, read through the jrt:/ file system (Java 9+).
 * <p>
 * Java 9 removed rt.jar and the sun.boot.class.path property, so the class path no longer lists the JDK's own classes.
 * Listing every class in the image means reading about 25,000 entries, so this lists package names once per JVM and
 * classes only for the packages asked for. On Java 8 the image is empty: the class path scan covers rt.jar.
 *
 * @author oshoukry
 */
final class RuntimeImage {
  private static final String CLASS_GLOB = "*" + Java.CLASS_EXTENSION;

  private final FileSystem jrt;
  private final ConcurrentMap<String, Set<String>> classNamesByPackage = new ConcurrentHashMap<String, Set<String>>();
  private Map<String, Set<String>> modulesByPackage;

  private RuntimeImage(FileSystem jrt) {
    this.jrt = jrt;
  }

  static RuntimeImage getInstance() {
    return Holder.INSTANCE;
  }

  private static class Holder {
    private static final RuntimeImage INSTANCE = open();
  }

  private static RuntimeImage open() {
    if (JavaRuntime.featureVersion() < 9)
      return new RuntimeImage(null);
    try {
      return new RuntimeImage(FileSystems.getFileSystem(URI.create("jrt:/")));
    } catch (RuntimeException unavailable) {
      LoggerFactory.getLogger(RuntimeImage.class).warn("Cannot read the runtime image through jrt:/ [{0}]", unavailable);
      return new RuntimeImage(null);
    }
  }

  /**
   * @return every package in the runtime image, for example "java.lang" and "jdk.internal.misc".
   */
  Set<String> getPackageNames() {
    return modulesByPackage().keySet();
  }

  /**
   * @param packageName a package name.
   * @return the fully qualified names of the classes directly in that package, empty if the image does not have it.
   */
  Set<String> getClassNames(String packageName) {
    Set<String> modules = modulesByPackage().get(packageName);
    if (modules == null)
      return Collections.emptySet();

    Set<String> cached = classNamesByPackage.get(packageName);
    if (cached != null)
      return cached;

    Set<String> classNames = new HashSet<String>();
    String directory = packageName.replace(Java.PACKAGE_DELIMITER, Java.PATH_DELIMITER);
    for (String module : modules) {
      try {
        DirectoryStream<Path> entries = Files.newDirectoryStream(jrt.getPath("/modules", module, directory), CLASS_GLOB);
        try {
          for (Path entry : entries) {
            String fileName = entry.getFileName().toString();
            classNames.add(packageName + Java.PACKAGE_DELIMITER
                + fileName.substring(0, fileName.length() - Java.CLASS_EXTENSION.length()));
          }
        } finally {
          entries.close();
        }
      } catch (IOException e) {
        LoggerFactory.getLogger(RuntimeImage.class).warn("Failed to list [{0}] in module [{1}]: {2}", packageName, module, e);
      }
    }
    Set<String> listed = Collections.unmodifiableSet(classNames);
    Set<String> raced = classNamesByPackage.putIfAbsent(packageName, listed);
    return raced == null ? listed : raced;
  }

  /**
   * @return every class in the runtime image. This reads the whole image; prefer {@link #getClassNames(String)}.
   */
  Set<String> getAllClassNames() {
    Set<String> all = new HashSet<String>();
    for (String packageName : getPackageNames())
      all.addAll(getClassNames(packageName));
    return all;
  }

  private synchronized Map<String, Set<String>> modulesByPackage() {
    if (modulesByPackage == null)
      modulesByPackage = Collections.unmodifiableMap(listModulesByPackage());
    return modulesByPackage;
  }

  private Map<String, Set<String>> listModulesByPackage() {
    Map<String, Set<String>> modules = new HashMap<String, Set<String>>();
    if (jrt == null)
      return modules;
    try {
      DirectoryStream<Path> packages = Files.newDirectoryStream(jrt.getPath("/packages"));
      try {
        for (Path packagePath : packages) {
          Set<String> moduleNames = new HashSet<String>();
          DirectoryStream<Path> links = Files.newDirectoryStream(packagePath);
          try {
            for (Path link : links)
              moduleNames.add(link.getFileName().toString());
          } finally {
            links.close();
          }
          modules.put(packagePath.getFileName().toString(), moduleNames);
        }
      } finally {
        packages.close();
      }
    } catch (IOException e) {
      LoggerFactory.getLogger(RuntimeImage.class).warn("Failed to list the runtime image packages: {0}", e);
    }
    return modules;
  }
}
