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

package com.openpojo.reflection.internal.runtime;

import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Timestamp;

import org.junit.Assume;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.junit.Assert.assertThat;

public class JavaRuntimeJdkClassTest {

  @Test
  public void aClassOfTheBootClassLoaderIsAJdkClass() {
    assertThat(JavaRuntime.isJdkClass(String.class), is(true));
  }

  /**
   * The boot class loader loads Timestamp on JDK 8, the platform class loader from JDK 9.
   */
  @Test
  public void aClassOfThePlatformClassLoaderIsAJdkClass() {
    Assume.assumeThat(Timestamp.class.getClassLoader(), notNullValue());
    assertThat(JavaRuntime.isJdkClass(Timestamp.class), is(true));
  }

  /**
   * The extension class loader loads SunJCE on JDK 8, the boot class loader from JDK 9.
   */
  @Test
  public void aClassOfTheExtensionClassLoaderIsAJdkClass() throws ClassNotFoundException {
    assertThat(JavaRuntime.isJdkClass(Class.forName("com.sun.crypto.provider.SunJCE")), is(true));
  }

  @Test
  public void aClassOnTheClassPathIsNot() {
    assertThat(JavaRuntime.isJdkClass(JavaRuntimeJdkClassTest.class), is(false));
  }

  @Test
  public void theExtensionClassLoaderIsTheAncestorJustBelowTheBootLoader() {
    final ClassLoader extension = new URLClassLoader(new URL[0], null);
    final ClassLoader application = new URLClassLoader(new URL[0], extension);
    final ClassLoader custom = new URLClassLoader(new URL[0], application);
    assertThat(JavaRuntime.extensionClassLoaderOf(custom), sameInstance(extension));
  }

  /**
   * A custom system class loader with no parent is not the JDK's: only the boot loader's classes are then.
   */
  @Test
  public void aSystemClassLoaderWithNoParentHasNoExtensionClassLoader() {
    assertThat(JavaRuntime.extensionClassLoaderOf(new URLClassLoader(new URL[0], null)), nullValue());
  }

  @Test
  public void parsesAJava8StyleSpecificationVersion() {
    assertThat(JavaRuntime.parseFeatureVersion("1.8"), is(8));
  }

  @Test
  public void parsesAModernSpecificationVersion() {
    assertThat(JavaRuntime.parseFeatureVersion("21"), is(21));
  }

  @Test
  public void parsesAnEmptySpecificationVersionAsJava8() {
    assertThat(JavaRuntime.parseFeatureVersion(""), is(8));
  }
}
