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

import java.util.List;
import java.util.stream.Stream;

/**
 * items() is named after its field but streams it; getTags() is named as tags' getter but returns another type.
 */
public class GettersOfAnotherType {
  private List<String> items;
  private List<String> tags;

  public Stream<String> items() {
    return items.stream();
  }

  public String getTags() {
    return String.join(",", tags);
  }
}
