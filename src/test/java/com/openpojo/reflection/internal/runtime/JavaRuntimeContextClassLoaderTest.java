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

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class JavaRuntimeContextClassLoaderTest {
  private ClassLoader original;

  @Before
  public void rememberTheContextClassLoader() {
    original = Thread.currentThread().getContextClassLoader();
  }

  @After
  public void restoreTheContextClassLoader() {
    Thread.currentThread().setContextClassLoader(original);
  }

  @Test
  public void isTheContextClassLoaderOfAThreadThatHasOne() {
    ClassLoader ofThisThread = new ClassLoader(original) {
    };
    Thread.currentThread().setContextClassLoader(ofThisThread);
    Assert.assertSame(ofThisThread, JavaRuntime.contextClassLoader());
  }

  @Test
  public void isOpenPojosClassLoaderOnAThreadThatHasNone() {
    Thread.currentThread().setContextClassLoader(null);
    Assert.assertSame(JavaRuntime.class.getClassLoader(), JavaRuntime.contextClassLoader());
  }
}
