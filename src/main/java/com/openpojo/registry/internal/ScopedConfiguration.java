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

package com.openpojo.registry.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.RandomGenerator;
import com.openpojo.random.internal.service.DefaultRandomGeneratorService;
import com.openpojo.random.service.RandomGeneratorService;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.registry.ServiceRegistrar;

/**
 * The configuration of a validator built by {@code ValidatorBuilder}: its seed, and the generators, prefixes and
 * bytecode check it was given. While that validator runs, on the thread that runs it, OpenPojo's static entry points
 * ({@code RandomFactory}, {@code AttributeHelper}, {@code RandomSource} and {@code PojoClassFactory}) apply it before
 * their defaults, and nothing they hold changes.
 * <br>
 * This is how those entry points find it: configure a validator through {@code ValidatorBuilder} rather than using this
 * class, which is internal to OpenPojo and may change.
 */
public final class ScopedConfiguration {
  private static final ThreadLocal<ScopedConfiguration> CURRENT = new ThreadLocal<ScopedConfiguration>();

  private final RandomGeneratorService randomGeneratorService;
  private final List<String> fieldPrefixes;
  private final List<String> getterPrefixes;
  private final List<String> setterPrefixes;
  private final long seed;
  private final boolean accessorsCheckedByBytecode;
  private final ThreadLocal<Random> random = new ThreadLocal<Random>() {
    @Override
    protected Random initialValue() {
      return new Random(seed);
    }
  };

  /**
   * @param randomGenerators
   *     generators used before the defaults.
   * @param fieldPrefixes
   *     field prefixes tried before the registered ones.
   * @param seed
   *     the seed of the random values.
   */
  public ScopedConfiguration(Collection<RandomGenerator> randomGenerators, Collection<String> fieldPrefixes,
                             long seed) {
    this(randomGenerators, fieldPrefixes, seed, false);
  }

  /**
   * @param randomGenerators
   *     generators used before the defaults.
   * @param fieldPrefixes
   *     field prefixes tried before the registered ones.
   * @param seed
   *     the seed of the random values.
   * @param accessorsCheckedByBytecode
   *     true to pass over a getter that its bytecode shows never reads its field, and a setter that never writes it.
   */
  public ScopedConfiguration(Collection<RandomGenerator> randomGenerators, Collection<String> fieldPrefixes,
                             long seed, boolean accessorsCheckedByBytecode) {
    this(randomGenerators, fieldPrefixes, Collections.<String>emptyList(), Collections.<String>emptyList(), seed,
        accessorsCheckedByBytecode);
  }

  /**
   * @param randomGenerators
   *     generators used before the defaults.
   * @param fieldPrefixes
   *     field prefixes tried before the registered ones.
   * @param getterPrefixes
   *     getter prefixes tried, in order, before get and is.
   * @param setterPrefixes
   *     setter prefixes tried, in order, before set.
   * @param seed
   *     the seed of the random values.
   * @param accessorsCheckedByBytecode
   *     true to pass over a getter that its bytecode shows never reads its field, and a setter that never writes it.
   */
  public ScopedConfiguration(Collection<RandomGenerator> randomGenerators, Collection<String> fieldPrefixes,
                             Collection<String> getterPrefixes, Collection<String> setterPrefixes, long seed,
                             boolean accessorsCheckedByBytecode) {
    this.accessorsCheckedByBytecode = accessorsCheckedByBytecode;
    randomGeneratorService = randomGenerators.isEmpty() ? null : new OverridingRandomGeneratorService(randomGenerators);
    this.fieldPrefixes = Collections.unmodifiableList(new ArrayList<String>(fieldPrefixes));
    this.getterPrefixes = Collections.unmodifiableList(new ArrayList<String>(getterPrefixes));
    this.setterPrefixes = Collections.unmodifiableList(new ArrayList<String>(setterPrefixes));
    this.seed = seed;
  }

  /**
   * @return the configuration applied on this thread, or null when none is.
   */
  public static ScopedConfiguration current() {
    return CURRENT.get();
  }

  /**
   * Apply this configuration on the current thread until {@link #leave(ScopedConfiguration)}.
   *
   * @return the configuration it replaces, to pass to {@link #leave(ScopedConfiguration)}.
   */
  public ScopedConfiguration enter() {
    ScopedConfiguration previous = CURRENT.get();
    CURRENT.set(this);
    return previous;
  }

  /**
   * Restore the configuration {@link #enter()} replaced.
   *
   * @param previous
   *     what {@link #enter()} returned.
   */
  public static void leave(ScopedConfiguration previous) {
    if (previous == null)
      CURRENT.remove();
    else
      CURRENT.set(previous);
  }

  /**
   * @return the generators to use, over the defaults, or null when this configuration has none of its own.
   */
  public RandomGeneratorService getRandomGeneratorService() {
    return randomGeneratorService;
  }

  /**
   * @return the generators of the validator running on this thread, over the defaults; the defaults when none runs or
   * it has none of its own.
   */
  public static RandomGeneratorService currentRandomGeneratorService() {
    final ScopedConfiguration current = CURRENT.get();
    if (current != null && current.randomGeneratorService != null)
      return current.randomGeneratorService;
    return ServiceRegistrar.getInstance().getRandomGeneratorService();
  }

  /**
   * @return the field prefixes to try before the registered ones.
   */
  public List<String> getFieldPrefixes() {
    return fieldPrefixes;
  }

  /**
   * @return the getter prefixes to try, in order, before get and is.
   */
  public List<String> getGetterPrefixes() {
    return getterPrefixes;
  }

  /**
   * @return the setter prefixes to try, in order, before set.
   */
  public List<String> getSetterPrefixes() {
    return setterPrefixes;
  }

  /**
   * @return the getter prefixes of the validator running on this thread; empty when none runs.
   */
  public static List<String> currentGetterPrefixes() {
    final ScopedConfiguration current = CURRENT.get();
    return current == null ? Collections.<String>emptyList() : current.getterPrefixes;
  }

  /**
   * @return the setter prefixes of the validator running on this thread; empty when none runs.
   */
  public static List<String> currentSetterPrefixes() {
    final ScopedConfiguration current = CURRENT.get();
    return current == null ? Collections.<String>emptyList() : current.setterPrefixes;
  }

  /**
   * @return true when this configuration changes which methods are the accessors of a field, so a PojoClass built
   * without it does not hold them: it has field, getter or setter prefixes, or checks accessors by bytecode.
   */
  public boolean changesAccessors() {
    return !fieldPrefixes.isEmpty() || !getterPrefixes.isEmpty() || !setterPrefixes.isEmpty()
        || accessorsCheckedByBytecode;
  }

  /**
   * @return true when a method is a field's getter only if its bytecode reads the field, and its setter only if it
   * writes it.
   */
  public boolean areAccessorsCheckedByBytecode() {
    return accessorsCheckedByBytecode;
  }

  /**
   * @return true when this thread runs a validator built with {@code ValidatorBuilder.withAccessorsCheckedByBytecode}.
   */
  public static boolean currentlyChecksAccessorsByBytecode() {
    final ScopedConfiguration current = CURRENT.get();
    return current != null && current.accessorsCheckedByBytecode;
  }

  /**
   * @return the seed of the random values.
   */
  public long getSeed() {
    return seed;
  }

  /**
   * @return the current thread's source of this configuration's seed, apart from the thread's own.
   */
  public Random getRandom() {
    return random.get();
  }

  private static final class OverridingRandomGeneratorService implements RandomGeneratorService {
    private final DefaultRandomGeneratorService overrides = new DefaultRandomGeneratorService();

    private OverridingRandomGeneratorService(Collection<RandomGenerator> randomGenerators) {
      for (RandomGenerator randomGenerator : randomGenerators)
        overrides.registerRandomGenerator(randomGenerator);
    }

    public String getName() {
      return getClass().getName();
    }

    public void registerRandomGenerator(RandomGenerator randomGenerator) {
      throw new UnsupportedOperationException("A validator's generators are fixed when it is built");
    }

    public Collection<Class<?>> getRegisteredTypes() {
      Set<Class<?>> registered = new LinkedHashSet<Class<?>>(overrides.getRegisteredTypes());
      registered.addAll(defaults().getRegisteredTypes());
      return Collections.unmodifiableSet(registered);
    }

    public void setDefaultRandomGenerator(RandomGenerator randomGenerator) {
      throw new UnsupportedOperationException("A validator's generators are fixed when it is built");
    }

    public RandomGenerator getDefaultRandomGenerator() {
      return defaults().getDefaultRandomGenerator();
    }

    public RandomGenerator getRandomGeneratorByType(Class<?> type) {
      if (overrides.getRegisteredTypes().contains(type))
        return overrides.getRandomGeneratorByType(type);
      if (defaults().getRegisteredTypes().contains(type))
        return defaults().getRandomGeneratorByType(type);
      RandomGenerator assignable = overrides.getRandomGeneratorByType(type);
      return assignable != null ? assignable : defaults().getRandomGeneratorByType(type);
    }

    public RandomGenerator getRandomGeneratorByParameterizable(Parameterizable type) {
      if (!type.isParameterized())
        return getRandomGeneratorByType(type.getType());
      if (overrides.getRegisteredTypes().contains(type.getType()))
        return overrides.getRandomGeneratorByParameterizable(type);
      if (generatesParameterized(defaults(), type.getType()))
        return defaults().getRandomGeneratorByParameterizable(type);
      RandomGenerator overridden = overrides.getRandomGeneratorByParameterizable(type);
      return overridden != null ? overridden : defaults().getRandomGeneratorByParameterizable(type);
    }

    private static boolean generatesParameterized(RandomGeneratorService service, Class<?> type) {
      return service.getRegisteredTypes().contains(type)
          && service.getRandomGeneratorByType(type) instanceof ParameterizableRandomGenerator;
    }

    private static RandomGeneratorService defaults() {
      return ServiceRegistrar.getInstance().getRandomGeneratorService();
    }
  }
}
