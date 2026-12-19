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

package com.openpojo.validation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.java.bytecode.asm.ASMDetector;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.registry.ScopedConfiguration;
import com.openpojo.validation.exception.ValidationException;
import com.openpojo.validation.impl.DefaultValidator;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;

/**
 * @author oshoukry
 */
public class ValidatorBuilder {

  private List<Rule> rules = new ArrayList<Rule>();
  private List<Tester> testers = new ArrayList<Tester>();
  private boolean stopAtFirstViolation;
  private final List<RandomGenerator> randomGenerators = new ArrayList<RandomGenerator>();
  private final Set<String> fieldPrefixes = new LinkedHashSet<String>();
  private Long seed;
  private boolean accessorsCheckedByBytecode;

  private ValidatorBuilder() {
  }

  public static ValidatorBuilder create() {
    return new ValidatorBuilder();
  }

  public ValidatorBuilder with(Rule... rules) {
    if (rules != null)
      for (Rule rule : rules) {
        if (rule != null)
          this.rules.add(rule);
      }
    return this;
  }

  public List<Rule> getRules() {
    return rules;
  }

  public ValidatorBuilder with(Tester... testers) {
    if (testers != null)
      for (Tester tester : testers) {
        if (tester != null)
          this.testers.add(tester);
      }
    return this;
  }

  public List<Tester> getTesters() {
    return testers;
  }

  /**
   * Fail with the first violation and run nothing after it, as OpenPojo did before 1.0.0, instead of reporting every
   * violation and skip of a run in one error.
   *
   * @return this builder.
   */
  public ValidatorBuilder stopAtFirstViolation() {
    stopAtFirstViolation = true;
    return this;
  }

  /**
   * Generate values with this generator, for its types, while the built validator runs, before the generators
   * registered with {@code RandomFactory.addRandomGenerator}. Other validators and later tests are not affected.
   *
   * @param randomGenerator
   *     the generator; null is ignored.
   * @return this builder.
   */
  public ValidatorBuilder withRandomGenerator(RandomGenerator randomGenerator) {
    if (randomGenerator != null)
      randomGenerators.add(randomGenerator);
    return this;
  }

  /**
   * Strip this prefix from field names to find their accessors, such as {@code m} to match {@code mName} with
   * {@code getName()}, while the built validator runs, before the prefixes registered with
   * {@code AttributeHelper.registerFieldPrefix}. Other validators and later tests are not affected.
   * <br>
   * A validator with a field prefix builds its own PojoClass for each class it validates, from the class, so a
   * PojoClass passed to it counts only for its class.
   *
   * @param prefix
   *     the prefix; null or empty is ignored.
   * @return this builder.
   */
  public ValidatorBuilder withFieldPrefix(String prefix) {
    if (prefix != null && prefix.length() > 0)
      fieldPrefixes.add(prefix);
    return this;
  }

  /**
   * Read the bytecode of a getter, such as {@code getSize()} or {@code size()} for a field {@code size}, before taking
   * it as the field's getter, while the built validator runs: a getter that never reads the field, as one that returns
   * {@code items.size()}, is passed over for the next name tried ({@code getSize()}, {@code isSize()}, then
   * {@code size()}). When none reads the field, {@code GetterTester} does not test it and {@code GetterMustExistRule}
   * reports the field as having no getter. Without it, such a getter is taken and {@code GetterTester} fails it. A
   * record's accessors are always its components' getters. Setters are not checked. Other validators and later tests
   * are not affected.
   * <br>
   * The bytecode is read with ASM: {@link #build()} fails without ASM 9 ({@code org.ow2.asm:asm}) on the classpath.
   * Like a field prefix, it makes the validator build its own PojoClass for each class it validates.
   *
   * @return this builder.
   */
  public ValidatorBuilder withAccessorsCheckedByBytecode() {
    accessorsCheckedByBytecode = true;
    return this;
  }

  /**
   * Draw the random values of the built validator from this seed instead of the JVM's, so its runs repeat whatever ran
   * before them. A failure names it as {@code ValidatorBuilder.withSeed(<seed>)}. The JVM's seed is not affected.
   *
   * @param seed
   *     the seed, such as one a failure named.
   * @return this builder.
   */
  public ValidatorBuilder withSeed(long seed) {
    this.seed = seed;
    return this;
  }

  public Validator build() {
    if (rules.size() == 0 && testers.size() == 0)
      throw ValidationException.getInstance("You must add at least 1 Rule or Tester before building Validator");
    if (accessorsCheckedByBytecode)
      requireASM(ASMDetector.getInstance().isASMLoaded(), ASMDetector.getInstance().isASM9(),
          ASMDetector.getInstance().getVersion().getVersion());
    Validator validator = new DefaultValidator(rules, testers, stopAtFirstViolation);
    if (randomGenerators.isEmpty() && fieldPrefixes.isEmpty() && seed == null && !accessorsCheckedByBytecode)
      return validator;
    return new ConfiguredValidator(validator,
        new ScopedConfiguration(randomGenerators, fieldPrefixes, seed, accessorsCheckedByBytecode));
  }

  static void requireASM(boolean asmLoaded, boolean asm9, String asmVersion) {
    if (!asmLoaded)
      throw ASMNotLoadedException.getInstance("withAccessorsCheckedByBytecode() reads bytecode with ASM, which is not"
          + " on the classpath. Add ASM 9.x (org.ow2.asm:asm) to the test classpath, or build the validator without"
          + " withAccessorsCheckedByBytecode()");
    if (!asm9)
      throw ASMNotLoadedException.getInstance("withAccessorsCheckedByBytecode() reads bytecode with ASM 9, and found ["
          + (asmVersion == null ? "an unreadable version" : asmVersion) + "] of ASM. Replace it with ASM 9.x"
          + " (org.ow2.asm:asm), or build the validator without withAccessorsCheckedByBytecode()");
  }

}
