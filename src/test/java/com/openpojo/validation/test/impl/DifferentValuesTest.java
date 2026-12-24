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

package com.openpojo.validation.test.impl;

import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class DifferentValuesTest {

  @Test
  public void aValueIsEqualToItself() {
    final Object value = new Object();
    assertThat(DifferentValues.areEqual(value, value), is(true));
    assertThat(DifferentValues.areEqual(null, null), is(true));
  }

  @Test
  public void nullIsEqualToNoValue() {
    assertThat(DifferentValues.areEqual(null, "a"), is(false));
    assertThat(DifferentValues.areEqual("a", null), is(false));
  }

  @Test
  public void arraysAreComparedByContent() {
    assertThat(DifferentValues.areEqual(new int[] { 1, 2 }, new int[] { 1, 2 }), is(true));
    assertThat(DifferentValues.areEqual(new int[] { 1, 2 }, new int[] { 1, 3 }), is(false));
    assertThat(DifferentValues.areEqual(new String[][] { { "a" } }, new String[][] { { "a" } }), is(true));
  }

  @Test
  public void valuesWhoseEqualsThrowsAreNotEqual() {
    assertThat(DifferentValues.areEqual(new EqualsThrows(), new EqualsThrows()), is(false));
  }

  private static final class EqualsThrows {
    @Override
    public boolean equals(Object other) {
      throw new IllegalStateException("equals() refused");
    }

    @Override
    public int hashCode() {
      return 1;
    }
  }
}
