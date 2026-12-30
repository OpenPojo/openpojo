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

package com.openpojo.reflection.internal.construct;

import com.openpojo.reflection.PojoMethod;

/**
 * One final field's link to the constructor argument it is assigned from.
 * <br>
 * This class is internal to OpenPojo and may change.
 *
 * @author oshoukry
 */
public final class ConstructorBinding {
  private final PojoMethod constructor;
  private final int parameterIndex;

  ConstructorBinding(final PojoMethod constructor, final int parameterIndex) {
    this.constructor = constructor;
    this.parameterIndex = parameterIndex;
  }

  public PojoMethod getConstructor() {
    return constructor;
  }

  public int getParameterIndex() {
    return parameterIndex;
  }

  @Override
  public String toString() {
    return "argument [" + parameterIndex + "] of constructor [" + constructor + "]";
  }
}
