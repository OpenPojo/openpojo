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

package com.openpojo.reflection.internal.impl.sample.classes;

import com.openpojo.reflection.internal.impl.sample.annotation.AnotherAnnotation;
import com.openpojo.reflection.internal.impl.sample.annotation.SomeAnnotation;

/**
 * @author oshoukry
 */
@SuppressWarnings("unused")
public final class PojoMethodClass {

  @SomeAnnotation
  public void methodWithAnnotation() {
  }

  @SomeAnnotation
  @AnotherAnnotation
  public void methodWithMultipleAnnotations() {

  }

  public void methodWithoutAnnotation() {

  }

  public final void finalMethod() {

  }

  public void nonFinalMethod() {

  }

  private void privateMethod() {

  }

  void packagePrivateMethod() {

  }

  protected void protectedMethod() {

  }

  public void publicMethod() {

  }

  public static void staticMethod() {

  }

  public void nonStaticMethod() {

  }

  public void isNotSyntheticMethod() {

  }
}
