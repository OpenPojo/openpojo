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

package com.example.broken;

public class Customer {
  private String name;
  private String email;

  public String getName() {
    return name;
  }

  // --8<-- [start:bug]
  public void setName(String name) {
    name = name; // meant this.name
  }
  // --8<-- [end:bug]

  public void setEmail(String email) {
    this.email = email;
  }
}
