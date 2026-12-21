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

package com.openpojo.reflection.internal.impl.sample.bytecode;

import java.util.concurrent.atomic.AtomicIntegerFieldUpdater;

/**
 * The getter and setter of count go through a field updater, with no instruction that reads or writes the field.
 */
public class CountedByAnUpdater {
  private static final AtomicIntegerFieldUpdater<CountedByAnUpdater> COUNT =
      AtomicIntegerFieldUpdater.newUpdater(CountedByAnUpdater.class, "count");
  private volatile int count;

  public int getCount() {
    return COUNT.get(this);
  }

  public void setCount(int count) {
    COUNT.set(this, count);
  }
}
