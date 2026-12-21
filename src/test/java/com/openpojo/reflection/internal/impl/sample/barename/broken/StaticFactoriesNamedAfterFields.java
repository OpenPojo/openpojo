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

package com.openpojo.reflection.internal.impl.sample.barename.broken;

/**
 * defaults() and label(String) are static factories that happen to share their names with instance fields.
 */
public class StaticFactoriesNamedAfterFields {
  private StaticFactoriesNamedAfterFields defaults;
  private String label;

  public static StaticFactoriesNamedAfterFields defaults() {
    return new StaticFactoriesNamedAfterFields();
  }

  public static StaticFactoriesNamedAfterFields label(String label) {
    StaticFactoriesNamedAfterFields labelled = new StaticFactoriesNamedAfterFields();
    labelled.label = label;
    return labelled;
  }
}
