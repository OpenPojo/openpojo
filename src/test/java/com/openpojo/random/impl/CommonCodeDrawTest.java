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

package com.openpojo.random.impl;

import java.util.Collection;
import java.util.Collections;

import com.openpojo.random.RandomGenerator;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * A generator over a small set of values repeats one by chance; the check for different values draws again (#245).
 */
public class CommonCodeDrawTest {

  @Test
  public void passesWhenOnlyTheLastDrawDiffers() {
    int allButTheLast = CommonCode.DRAWS_FOR_A_DIFFERENT_VALUE;

    CommonCode.testDoGenerateForClass(new RepeatingGenerator(allButTheLast, 'd'), Character.class);
  }

  @Test
  public void failsWhenEveryDrawIsTheSame() {
    RepeatingGenerator generator = new RepeatingGenerator(Integer.MAX_VALUE, 'd');
    try {
      CommonCode.testDoGenerateForClass(generator, Character.class);
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(),
          containsString("generating the same values for type=[" + Character.class + "]"));
      Assert.assertEquals("The first value, then the draws for a different one",
          1 + CommonCode.DRAWS_FOR_A_DIFFERENT_VALUE, generator.draws);
      return;
    }
    Assert.fail("A generator that always returns the same value should fail");
  }

  @Test
  public void failsWhenTheDifferentValueIsNull() {
    assertRefusesAsTheDifferentValue(null);
  }

  @Test
  public void failsWhenTheDifferentValueIsOfAnotherType() {
    assertRefusesAsTheDifferentValue("a String");
  }

  private static void assertRefusesAsTheDifferentValue(Object different) {
    try {
      CommonCode.testDoGenerateForClass(new RepeatingGenerator(1, different), Character.class);
    } catch (AssertionError expected) {
      assertThat(expected.getMessage(), containsString("received=[" + different + "] instead"));
      return;
    }
    Assert.fail("[" + different + "] is not a Character, so it should fail");
  }

  private static final class RepeatingGenerator implements RandomGenerator {
    private final int repeats;
    private final Object different;
    private int draws;

    private RepeatingGenerator(int repeats, Object different) {
      this.repeats = repeats;
      this.different = different;
    }

    public Collection<Class<?>> getTypes() {
      return Collections.<Class<?>>singletonList(Character.class);
    }

    public Object doGenerate(Class<?> type) {
      draws++;
      return draws <= repeats ? 'r' : different;
    }
  }
}
