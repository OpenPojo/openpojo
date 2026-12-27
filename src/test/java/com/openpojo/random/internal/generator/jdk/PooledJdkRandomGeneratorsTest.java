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

package com.openpojo.random.internal.generator.jdk;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;

import com.openpojo.random.RandomSource;
import org.junit.Assert;
import org.junit.Test;

/**
 * The pools are in a fixed order, so the seed alone decides the pick.
 */
public class PooledJdkRandomGeneratorsTest {

  @Test
  public void picksFromTheCharsetsInNameOrder() {
    final List<Charset> byName = new ArrayList<Charset>(Charset.availableCharsets().values());
    for (int attempt = 0; attempt < 20; attempt++) {
      RandomSource.reseed("a charset " + attempt);
      final Charset expected = byName.get(RandomSource.getRandom().nextInt(byName.size()));
      RandomSource.reseed("a charset " + attempt);

      Assert.assertEquals(expected, CharsetRandomGenerator.getInstance().doGenerate(Charset.class));
    }
  }

  @Test
  public void picksFromTheCurrenciesInCodeOrder() {
    final List<Currency> byCode = new ArrayList<Currency>(Currency.getAvailableCurrencies());
    Collections.sort(byCode, new Comparator<Currency>() {
      public int compare(Currency first, Currency second) {
        return first.getCurrencyCode().compareTo(second.getCurrencyCode());
      }
    });
    for (int attempt = 0; attempt < 20; attempt++) {
      RandomSource.reseed("a currency " + attempt);
      final Currency expected = byCode.get(RandomSource.getRandom().nextInt(byCode.size()));
      RandomSource.reseed("a currency " + attempt);

      Assert.assertEquals(expected, CurrencyRandomGenerator.getInstance().doGenerate(Currency.class));
    }
  }
}
