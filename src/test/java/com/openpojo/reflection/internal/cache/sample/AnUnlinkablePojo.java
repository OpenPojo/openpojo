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

package com.openpojo.reflection.internal.cache.sample;

import com.openpojo.reflection.PojoClass;

/**
 * Its field's type is in OpenPojo's main classes, which a loader that sees only the test classes cannot find, so its
 * fields fail to link there.
 */
public class AnUnlinkablePojo {
  private PojoClass pojoClass;

  public PojoClass getPojoClass() {
    return pojoClass;
  }
}
