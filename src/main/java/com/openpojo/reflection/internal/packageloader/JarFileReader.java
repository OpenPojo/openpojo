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
import java.lang.reflect.Type;
import java.net.JarURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.runtime.Java;

import static com.openpojo.reflection.internal.packageloader.Helper.getFQClassName;
import static com.openpojo.reflection.internal.packageloader.Helper.isClass;

/**
 * This is a facade that simplifies reading classes out of a JarFile.
 * This class is also lazy loading classes upon demand, and will not initialize any of the loaded classes.
 * <p>
 * The class names and the manifest are read when the reader is made, so it keeps no jar open. A jar that fails to read
 * makes a reader that is not valid, holds no classes and keeps the failure.
 *
 * @author oshoukry
 */
public class JarFileReader {

  private final String name;
  private final Set<String> classNames;
  private final Map<String, String> manifestEntries;
  private final Throwable failure;
  private final Throwable manifestFailure;

  private JarFileReader(JarFile jarFile) {
    name = jarFile.getName();
    classNames = readClassNames(jarFile);
    failure = null;

    Map<String, String> entries = Collections.emptyMap();
    Throwable entriesFailure = null;
    try {
      entries = readManifestEntries(jarFile);
    } catch (Throwable e) {
      entriesFailure = e;
    }
    manifestEntries = entries;
    manifestFailure = entriesFailure;
  }

  private JarFileReader(String name, Throwable failure) {
    this.name = name;
    this.failure = failure;
    classNames = Collections.emptySet();
    manifestEntries = Collections.emptyMap();
    manifestFailure = failure;
  }

  public static JarFileReader getInstance(String jarFilePath) {
    try {
      return readAndClose(new JarFile(jarFilePath, true));
    } catch (Throwable failure) {
      return new JarFileReader(jarFilePath, failure);
    }
  }

  /**
   * A connection that uses caches hands out the JarFile the JDK shares with every other reader of that jar, class
   * loaders included, so only the JarFile of one that does not is closed.
   */
  public static JarFileReader getInstance(URL jarURL) {
    try {
      JarURLConnection connection = (JarURLConnection) jarURL.openConnection();
      JarFile jarFile = connection.getJarFile();
      return connection.getUseCaches() ? new JarFileReader(jarFile) : readAndClose(jarFile);
    } catch (Throwable failure) {
      return new JarFileReader(String.valueOf(jarURL), failure);
    }
  }

  /**
   * A jar that fails to close was still read, and closing it must not hide why it failed to read.
   */
  private static JarFileReader readAndClose(JarFile jarFile) {
    try {
      return new JarFileReader(jarFile);
    } finally {
      try {
        jarFile.close();
      } catch (IOException | RuntimeException ignored) {
      }
    }
  }

  /**
   * @return true when the class names were read.
   */
  public boolean isValid() {
    return failure == null;
  }

  /**
   * @return why the jar failed to read, or null when this reader is valid.
   */
  public Throwable getFailure() {
    return failure;
  }

  /**
   * @return the main attributes of the manifest, none when the jar has no manifest.
   * @throws ReflectionException
   *     when the jar or its manifest failed to read.
   */
  public Map<String, String> getManifestEntries() {
    if (manifestFailure != null)
      throw ReflectionException.getInstance("Failed to load Manifest-File for: " + name, manifestFailure);
    return manifestEntries;
  }

  public String getManifestEntry(String name) {
    return getManifestEntries().get(name);
  }

  private static Map<String, String> readManifestEntries(JarFile jarFile) throws IOException {
    Manifest manifest = jarFile.getManifest();
    if (manifest == null)
      return Collections.emptyMap();

    Map<String, String> manifestEntries = new HashMap<String, String>();
    for (Map.Entry<Object, Object> entry : manifest.getMainAttributes().entrySet())
      manifestEntries.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
    return Collections.unmodifiableMap(manifestEntries);
  }

  private static Set<String> readClassNames(JarFile jarFile) {
    Set<String> classNames = new HashSet<String>();
    for (JarEntry entry : Collections.list(jarFile.entries()))
      if (isClass(entry.getName()))
        classNames.add(getFQClassName(entry.getName()));
    return Collections.unmodifiableSet(classNames);
  }

  public Set<Type> getTypesInPackage(String packageName) {
    return Helper.loadClassesFromGivenPackage(classNames, packageName);
  }

  public Set<String> getSubPackagesOfPackage(String packageName) {
    return Helper.getSubPackagesOfPackage(classNames, packageName);
  }

  /**
   * @return the names of the classes in the jar, none when it failed to read.
   */
  public Set<String> getClassNames() {
    return classNames;
  }

  public static String getJarFileNameFromURLPath(String name) {
    String fileName = "";

    if (null != name && name.indexOf(Java.JAR_FILE_PATH_SEPARATOR) > 0) {
      fileName = name.substring(0, name.indexOf(Java.JAR_FILE_PATH_SEPARATOR));
      try {
        URLToFileSystemAdapter urlToFileSystemAdapter = new URLToFileSystemAdapter(new URL(fileName));
        fileName = urlToFileSystemAdapter.getAsFile().getAbsolutePath();
      } catch (MalformedURLException ignored) {
      }
    }

    return fileName;
  }
}
