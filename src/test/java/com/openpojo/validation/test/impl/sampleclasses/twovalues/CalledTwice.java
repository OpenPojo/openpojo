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

package com.openpojo.validation.test.impl.sampleclasses.twovalues;

import java.util.Collections;
import java.util.List;

/**
 * Accessors that hold for the first value they are tested with and not for a second one on the same instance.
 */
public final class CalledTwice {

  public static class SetterRefusingASecondCall {
    private String id;

    public String getId() {
      return id;
    }

    public void setId(String id) {
      if (this.id != null)
        throw new IllegalStateException("id is already set");
      this.id = id;
    }
  }

  public static class SetterIgnoringASecondCall {
    private String id;

    public String getId() {
      return id;
    }

    public void setId(String id) {
      if (this.id == null)
        this.id = id;
    }
  }

  public static class GetterCachingAView {
    private List<String> items;
    private List<String> view;

    public List<String> getItems() {
      if (view == null)
        view = Collections.unmodifiableList(items);
      return view;
    }

    public void setItems(List<String> items) {
      this.items = items;
      this.view = null;
    }
  }

  public static final class WitherReturningItsFirstCopy {
    private final String name;
    private WitherReturningItsFirstCopy firstCopy;

    public WitherReturningItsFirstCopy(String name) {
      this.name = name;
    }

    public String getName() {
      return name;
    }

    public WitherReturningItsFirstCopy withName(String name) {
      if (firstCopy == null)
        firstCopy = new WitherReturningItsFirstCopy(name);
      return firstCopy;
    }
  }

  private CalledTwice() {
  }
}
