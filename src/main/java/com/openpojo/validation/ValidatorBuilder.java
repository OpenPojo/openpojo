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

package com.openpojo.validation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.internal.bytecode.asm.ASMRequirement;
import com.openpojo.reflection.internal.version.Version;
import com.openpojo.registry.internal.ScopedConfiguration;
import com.openpojo.validation.exception.ValidationException;
import com.openpojo.validation.internal.DefaultValidator;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;

/**
 * Builds a {@link Validator} from rules, testers and a configuration of its own: random generators, accessor prefixes,
 * the bytecode check of accessors and a seed. The configuration applies while the validator runs, on the thread that
 * runs it. A validator run while another is already running on the thread, from a rule or a tester, uses the
 * configuration of the one already running in place of its own, seed included, and logs a warning.
 *
 * @author oshoukry
 */
public class ValidatorBuilder {
  private static final String BYTECODE_CHECK_NEEDS_ASM = "withAccessorsCheckedByBytecode() reads bytecode with ASM: ";
  private static final String WITHOUT_THE_BYTECODE_CHECK =
      ", or build the validator without withAccessorsCheckedByBytecode()";

  private List<Rule> rules = new ArrayList<Rule>();
  private List<Tester> testers = new ArrayList<Tester>();
  private boolean stopAtFirstViolation;
  private final List<RandomGenerator> randomGenerators = new ArrayList<RandomGenerator>();
  private final Set<String> fieldPrefixes = new LinkedHashSet<String>();
  private final Set<String> getterPrefixes = new LinkedHashSet<String>();
  private final Set<String> setterPrefixes = new LinkedHashSet<String>();
  private long seed = new Random().nextLong();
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
   * {@code getName()}, while the built validator runs. Other validators and later tests are not affected.
   * <br>
   * A validator with a field prefix builds its own PojoClass for each class it validates, from the class, so a
   * PojoClass passed to it counts only for its class.
   * <br>
   * Until 2.0, prefixes registered with the deprecated {@code AttributeHelper.registerFieldPrefix} are still tried,
   * after the validator's own.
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
   * Take a method named with this prefix and a field's name as the field's getter, such as {@code has} to make
   * {@code hasExtensions()} the getter of {@code extensions}, while the built validator runs. Other validators and
   * later tests are not affected.
   * <br>
   * The prefixes are tried in the order they were added, before {@code get} and {@code is}, so {@code hasActive()} is
   * the getter of {@code active} even when {@code isActive()} exists, and {@code isActive()} is then not tested;
   * {@code get}, {@code is}, then the field's bare name, {@code extensions()}, are still tried after them. A prefix
   * applies to a field of any type, and the method must return a type the field's value fits: {@code boolean
   * hasItems()} is not the getter of a list {@code items}. It must be static exactly when the field is, and an abstract
   * one is passed over for the next name. It takes the forms {@code get} does: {@code hasaField()} and Lombok's
   * {@code hasAField()} for a field {@code aField}, and the name without a field prefix, {@code hasName()} for
   * {@code mName}.
   * <br>
   * Like a field prefix, it makes the validator build its own PojoClass for each class it validates.
   *
   * @param prefix
   *     the prefix, such as {@code has}; null or empty is ignored.
   * @return this builder.
   */
  public ValidatorBuilder withGetterPrefix(String prefix) {
    if (prefix != null && prefix.length() > 0)
      getterPrefixes.add(prefix);
    return this;
  }

  /**
   * Take a method named with this prefix and a field's name as the field's setter, such as {@code with} to make
   * {@code withName(..)} the setter of {@code name}, while the built validator runs. Other validators and later tests
   * are not affected.
   * <br>
   * The prefixes are tried in the order they were added, before {@code set}, so {@code withName(..)} is the setter of
   * {@code name} even when {@code setName(..)} exists, and {@code setName(..)} is then not tested; {@code set}, then
   * the field's bare name, {@code name(..)}, are still tried after them. Such a setter may return anything: one that
   * returns the instance, a fluent setter, is checked by {@code SetterTester} as any other, and one that returns
   * another instance of its class with the value, without setting it on its own instance, a wither as Lombok's
   * {@code @With} makes, is checked as a wither. It is found on a final field too, though {@code SetterMustExistRule}
   * still asks no final field for a setter. It must be static exactly when the field is, and a static one that returns
   * an instance of its class is a factory, not a setter: a static {@code withName(..)} that returns a new instance is
   * the setter of no field {@code name}, static or not. An abstract one is passed over for the next name. It takes the
   * forms {@code set} does: {@code withaField(..)} and Lombok's {@code withAField(..)} for a field {@code aField},
   * {@code withActive(..)} for a field {@code isActive}, and the name without a field prefix, {@code withName(..)} for
   * {@code mName}.
   * <br>
   * Like a field prefix, it makes the validator build its own PojoClass for each class it validates.
   *
   * @param prefix
   *     the prefix, such as {@code with}; null or empty is ignored.
   * @return this builder.
   */
  public ValidatorBuilder withSetterPrefix(String prefix) {
    if (prefix != null && prefix.length() > 0)
      setterPrefixes.add(prefix);
    return this;
  }

  /**
   * Read the bytecode of an accessor, such as {@code getSize()}, {@code size()}, {@code setSize(int)} or
   * {@code size(int)} for a field {@code size}, before taking it as the field's getter or setter, while the built
   * validator runs. A getter that never reads the field, as one that returns {@code items.size()}, and a setter that
   * neither writes the field nor makes an instance of its class, as one that trims a list, are passed over for the
   * next name tried ({@code getSize()}, {@code isSize()}, then {@code size()}; {@code setSize(..)}, then
   * {@code size(..)}). A wither, which makes an instance of its class, is still a setter. When none is left,
   * {@code GetterTester} or {@code SetterTester} does not test the field and {@code GetterMustExistRule} or
   * {@code SetterMustExistRule} reports it. Without it, such an accessor is taken and its tester fails it. A record's
   * accessors are always its components' getters. Other validators and later tests are not affected.
   * <br>
   * The bytecode is read with ASM: {@link #build()} fails without ASM 9 ({@code org.ow2.asm:asm}) on the classpath.
   * It is read for every class the validator finds accessors of, the classes of the random values it builds included,
   * JDK classes excepted; the run fails on a class whose class file ASM cannot read, as one compiled for a newer JDK
   * than ASM knows. Like a field prefix, it makes the validator build its own PojoClass for each class it validates.
   *
   * @return this builder.
   */
  public ValidatorBuilder withAccessorsCheckedByBytecode() {
    accessorsCheckedByBytecode = true;
    return this;
  }

  /**
   * Draw the random values of the built validator from this seed, so its testers draw the same values on any thread,
   * whatever ran before them. Without it, the validator draws from a seed its builder made when it was created, the
   * same for every validator the builder builds. A failure names the seed of its validator as
   * {@code ValidatorBuilder.withSeed(<seed>L)}, whether it was given here or made by the builder, and the validator
   * logs it at DEBUG each time it starts, under the logger {@code com.openpojo.validation.Validator}, for a run that
   * never gets to fail.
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
      ASMRequirement.require(BYTECODE_CHECK_NEEDS_ASM, WITHOUT_THE_BYTECODE_CHECK);
    return new ConfiguredValidator(new DefaultValidator(rules, testers, stopAtFirstViolation),
        new ScopedConfiguration(randomGenerators, fieldPrefixes, getterPrefixes, setterPrefixes, seed,
            accessorsCheckedByBytecode));
  }

  static void requireASM(boolean asmLoaded, Version asmVersion, boolean asmIsASM9) {
    ASMRequirement.require(BYTECODE_CHECK_NEEDS_ASM, WITHOUT_THE_BYTECODE_CHECK, asmLoaded, asmVersion, asmIsASM9);
  }
}
