/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;

import com.openpojo.random.RandomGenerator;
import com.openpojo.random.RandomSource;

/**
 * Picks one of the JDK's available currencies, in code order so the seed repeats the pick.
 *
 * @author oshoukry
 */
public final class CurrencyRandomGenerator implements RandomGenerator {
  private static final Class<?>[] TYPES = new Class<?>[] { Currency.class };
  private static final CurrencyRandomGenerator INSTANCE = new CurrencyRandomGenerator();
  private final List<Currency> currencies;

  public static CurrencyRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Arrays.asList(TYPES);
  }

  public Object doGenerate(final Class<?> type) {
    return currencies.get(RandomSource.getRandom().nextInt(currencies.size()));
  }

  private CurrencyRandomGenerator() {
    final List<Currency> byCode = new ArrayList<Currency>(Currency.getAvailableCurrencies());
    Collections.sort(byCode, new Comparator<Currency>() {
      public int compare(Currency first, Currency second) {
        return first.getCurrencyCode().compareTo(second.getCurrencyCode());
      }
    });
    currencies = Collections.unmodifiableList(byCode);
  }
}
