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

/**
 * Classes whose only constructor takes their fields, so each instance starts with random values: a second value
 * tested on another instance could match a wrong accessor there by chance.
 */
public final class BuiltThroughArguments {

  public static class EmptySetter {
    private boolean open;
    private boolean paid;

    public EmptySetter(boolean open, boolean paid) {
      this.open = open;
      this.paid = paid;
    }

    public boolean isOpen() {
      return open;
    }

    public void setOpen(boolean open) {
    }

    public boolean isPaid() {
      return paid;
    }

    public void setPaid(boolean paid) {
      this.paid = paid;
    }
  }

  public static class GetterOfAnotherField {
    private boolean open;
    private boolean paid;

    public GetterOfAnotherField(boolean open, boolean paid) {
      this.open = open;
      this.paid = paid;
    }

    public boolean isOpen() {
      return paid;
    }

    public boolean isPaid() {
      return paid;
    }
  }

  private BuiltThroughArguments() {
  }
}
