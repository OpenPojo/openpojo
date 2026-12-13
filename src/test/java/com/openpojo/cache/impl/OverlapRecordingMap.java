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

package com.openpojo.cache.impl;

import java.util.HashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A map that records whether two threads were ever inside it at once.
 */
class OverlapRecordingMap extends HashMap<String, String> {
  private static final long serialVersionUID = 1L;
  private final transient AtomicInteger inside = new AtomicInteger();
  private final transient AtomicBoolean overlapped = new AtomicBoolean();

  boolean overlapped() {
    return overlapped.get();
  }

  @Override
  public String get(Object key) {
    enter();
    try {
      return super.get(key);
    } finally {
      leave();
    }
  }

  @Override
  public String put(String key, String value) {
    enter();
    try {
      return super.put(key, value);
    } finally {
      leave();
    }
  }

  @Override
  public void clear() {
    enter();
    try {
      super.clear();
    } finally {
      leave();
    }
  }

  private void enter() {
    if (inside.incrementAndGet() > 1)
      overlapped.set(true);
    for (int i = 0; i < 100; i++)
      Thread.yield();
  }

  private void leave() {
    inside.decrementAndGet();
  }
}
