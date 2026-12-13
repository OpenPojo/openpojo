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

package com.openpojo.reflection.construct.sampleclasses;

/**
 * Two constructors need a RefusedForWantOfASM argument. The (String, int, ..) one could have bound name and count, the
 * (Long, ..) one total; name is bound through (String) anyway, and no constructor takes a boolean for flag.
 */
public class FinalFieldsWithConstructorsRefusedForASM {
  private final String name;
  private final Integer count;
  private final long total;
  private final boolean flag;

  public FinalFieldsWithConstructorsRefusedForASM(String name) {
    this.name = name;
    this.count = 0;
    this.total = 0;
    this.flag = true;
  }

  public FinalFieldsWithConstructorsRefusedForASM(String name, int count, RefusedForWantOfASM refused) {
    this.name = name;
    this.count = count;
    this.total = 0;
    this.flag = true;
  }

  public FinalFieldsWithConstructorsRefusedForASM(Long total, RefusedForWantOfASM refused) {
    this.name = "fixed";
    this.count = 0;
    this.total = total;
    this.flag = true;
  }
}
