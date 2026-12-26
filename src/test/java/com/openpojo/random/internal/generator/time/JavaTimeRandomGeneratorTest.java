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

package com.openpojo.random.internal.generator.time;

import java.time.LocalDate;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import org.junit.Assert;
import org.junit.Test;

public class JavaTimeRandomGeneratorTest {
  private final RandomGenerator generator = JavaTimeRandomGenerator.getInstance();

  @Test
  public void shouldGenerateEveryDeclaredTypeAndVaryIt() {
    Assert.assertEquals(11, generator.getTypes().size());
    for (Class<?> type : generator.getTypes()) {
      Object first = generator.doGenerate(type);
      Assert.assertNotNull("Null for " + type, first);
      Assert.assertTrue("Wrong type for " + type + ": " + first.getClass(), type.isInstance(first));

      boolean varied = false;
      for (int attempt = 0; attempt < 10 && !varied; attempt++)
        varied = !first.equals(generator.doGenerate(type));
      Assert.assertTrue("Always the same value for " + type, varied);
    }
  }

  @Test
  public void randomFactoryUsesItForJavaTimeTypes() {
    Assert.assertNotNull(RandomFactory.getRandomValue(LocalDate.class));
  }
}
