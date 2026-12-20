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

package com.openpojo.random.generator;

import java.util.Collection;
import java.util.Collections;

import com.openpojo.random.RandomGenerator;
import org.junit.Assert;
import org.junit.Test;

/**
 * A generator over a small set of values repeats one by chance; the check for different values draws again (#237).
 */
public class AbstractGeneratorTestDrawTest {

  @Test
  public void aValueRepeatedByChanceIsDrawnAgain() {
    RepeatingGenerator generator = new RepeatingGenerator(AbstractGeneratorTest.DRAWS_FOR_A_DIFFERENT_VALUE - 1);

    Object drawn = AbstractGeneratorTest.drawDifferentFrom(RepeatingGenerator.REPEATED, generator);

    Assert.assertEquals(RepeatingGenerator.DIFFERENT, drawn);
  }

  @Test
  public void aGeneratorThatOnlyRepeatsReturnsTheRepeatedValue() {
    RepeatingGenerator generator = new RepeatingGenerator(AbstractGeneratorTest.DRAWS_FOR_A_DIFFERENT_VALUE);

    Object drawn = AbstractGeneratorTest.drawDifferentFrom(RepeatingGenerator.REPEATED, generator);

    Assert.assertEquals(RepeatingGenerator.REPEATED, drawn);
    Assert.assertEquals(AbstractGeneratorTest.DRAWS_FOR_A_DIFFERENT_VALUE, generator.draws);
  }

  private static final class RepeatingGenerator implements RandomGenerator {
    private static final String REPEATED = "repeated";
    private static final String DIFFERENT = "different";
    private final int repeats;
    private int draws;

    private RepeatingGenerator(int repeats) {
      this.repeats = repeats;
    }

    public Collection<Class<?>> getTypes() {
      return Collections.<Class<?>>singletonList(String.class);
    }

    public Object doGenerate(Class<?> type) {
      draws++;
      return draws <= repeats ? REPEATED : DIFFERENT;
    }
  }
}
