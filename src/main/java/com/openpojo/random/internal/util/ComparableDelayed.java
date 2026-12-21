/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.random.internal.util;

import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

import com.openpojo.random.RandomSource;

/**
 * @author oshoukry
 */
public class ComparableDelayed implements Delayed {
  private static final int DELAYS = 5;
  private static final int EARLIEST = -3;
  private final long delay = RandomSource.getRandom().nextInt(DELAYS) + EARLIEST;
  private final int hashCode = RandomSource.getRandom().nextInt();

  public long getDelay(TimeUnit unit) {
    return delay;
  }

  public int compareTo(Delayed other) {
    if (other == null || this.hashCode() > other.hashCode())
      return 1;
    if (this.hashCode() == other.hashCode())
      return 0;
    return -1;
  }

  @Override
  public int hashCode() {
    return hashCode;
  }
}
