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

package com.openpojo.reflection.internal.construct;

import java.util.Collection;
import java.util.Collections;

import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.construct.sampleclasses.AChildHidingItsParentsName;
import com.openpojo.reflection.construct.sampleclasses.AFinalFieldAssignedByConstructorsOfOneLength;
import com.openpojo.reflection.construct.sampleclasses.FinalFieldsAssignedCrosswise;
import com.openpojo.reflection.construct.sampleclasses.FinalFieldsAssignedFromConstructor;
import com.openpojo.reflection.construct.sampleclasses.FinalFieldsNotFromArguments;
import com.openpojo.reflection.construct.sampleclasses.FinalFieldsWatchedForWrites;
import com.openpojo.reflection.construct.sampleclasses.FinalFieldsWithConstructorsRefusedForASM;
import com.openpojo.reflection.construct.sampleclasses.FinalFieldsWithRejectingConstructor;
import com.openpojo.reflection.construct.sampleclasses.RefusedForWantOfASM;
import com.openpojo.reflection.java.bytecode.asm.ASMException;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.registry.internal.ScopedConfiguration;
import org.junit.BeforeClass;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.junit.Assert.assertThat;

public class ConstructorBinderTest {

  @Test
  public void shouldBindEachFinalFieldToTheArgumentAssignedToIt() {
    PojoClass pojoClass = getPojoClass(FinalFieldsAssignedFromConstructor.class);
    ConstructorBindings bindings = ConstructorBinder.bindFinalFields(pojoClass);

    assertThat(parameterIndexOf(bindings, pojoClass, "name"), is(0));
    assertThat(parameterIndexOf(bindings, pojoClass, "age"), is(1));
    assertThat(parameterIndexOf(bindings, pojoClass, "active"), is(2));
  }

  @Test
  public void shouldBindOnlyTheClassesOwnFinalFieldsUnlessAskedForTheHierarchy() {
    PojoClass child = getPojoClass(AChildHidingItsParentsName.class);

    ConstructorBindings own = ConstructorBinder.bindFinalFields(child);
    assertThat(parameterIndexOf(own, child, "name"), is(1));
    assertThat(own.get(field(child.getSuperClass(), "name")), nullValue());
  }

  @Test
  public void shouldBindAnInheritedFinalFieldPassedThroughSuperApartFromTheFieldHidingIt() {
    PojoClass child = getPojoClass(AChildHidingItsParentsName.class);
    ConstructorBindings bindings = ConstructorBinder.bindFinalFieldsUpTheHierarchy(child);

    ConstructorBinding inherited = bindings.get(field(child.getSuperClass(), "name"));
    assertThat("No binding for the inherited field name", inherited, notNullValue());
    assertThat(inherited.getParameterIndex(), is(0));
    assertThat(parameterIndexOf(bindings, child, "name"), is(1));
  }

  @Test
  public void shouldBindFieldsThatHoldAnEqualCopyOfTheArgument() {
    PojoClass pojoClass = getPojoClass(FinalFieldsAssignedFromConstructor.class);
    ConstructorBindings bindings = ConstructorBinder.bindFinalFields(pojoClass);

    assertThat(parameterIndexOf(bindings, pojoClass, "tags"), is(3));
  }

  @Test
  public void shouldBindByObservedValueNotByName() {
    PojoClass pojoClass = getPojoClass(FinalFieldsAssignedCrosswise.class);
    ConstructorBindings bindings = ConstructorBinder.bindFinalFields(pojoClass);

    assertThat(parameterIndexOf(bindings, pojoClass, "first"), is(1));
    assertThat(parameterIndexOf(bindings, pojoClass, "second"), is(0));
  }

  @Test
  public void shouldNotBindFieldsThatAreDerivedConstantOrCombined() {
    PojoClass pojoClass = getPojoClass(FinalFieldsNotFromArguments.class);
    ConstructorBindings bindings = ConstructorBinder.bindFinalFields(pojoClass);

    assertThat(parameterIndexOf(bindings, pojoClass, "name"), is(0));
    assertThat(bindings.get(field(pojoClass, "upperName")), nullValue());
    assertThat(bindings.get(field(pojoClass, "alwaysTrue")), nullValue());
    assertThat(bindings.get(field(pojoClass, "joined")), nullValue());
  }

  /**
   * A string with no lower case letters survives toUpperCase, so upperName matches the name argument for such values.
   * Here the baseline and changed values are such strings; the confirming probes, which are not, must reject the
   * binding (#211).
   */
  @Test
  public void shouldNotBindADerivedFieldThatMatchesItsArgumentForTheFirstValuesTried() {
    PojoClass pojoClass = getPojoClass(FinalFieldsNotFromArguments.class);
    ScopedConfiguration previous = new ScopedConfiguration(
        Collections.<RandomGenerator>singletonList(new DigitsFirstThenLetters(4)), Collections.<String>emptyList(), 0L)
        .enter();
    try {
      ConstructorBindings bindings = ConstructorBinder.bindFinalFields(pojoClass);
      assertThat(bindings.get(field(pojoClass, "upperName")), nullValue());
      assertThat(parameterIndexOf(bindings, pojoClass, "name"), is(0));
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  @Test
  public void shouldSkipConstructorsThatRejectRandomArguments() {
    PojoClass pojoClass = getPojoClass(FinalFieldsWithRejectingConstructor.class);
    ConstructorBindings bindings = ConstructorBinder.bindFinalFields(pojoClass);

    assertThat(bindings.get(field(pojoClass, "name")), nullValue());
  }

  @Test
  public void shouldBindThroughTheFirstByParameterTypeNameOfTwoConstructorsOfOneLength() {
    PojoClass pojoClass = getPojoClass(AFinalFieldAssignedByConstructorsOfOneLength.class);
    ConstructorBinding binding = ConstructorBinder.bindFinalFields(pojoClass).get(field(pojoClass, "value"));

    assertThat("No binding for the field value", binding, notNullValue());
    assertThat(binding.getConstructor().getParameterTypes(), is(new Class<?>[] { String.class }));
  }

  @Test
  public void shouldGenerateANonNullBoundArgument() {
    PojoClass pojoClass = getPojoClass(FinalFieldsAssignedCrosswise.class);
    ConstructorBinding binding = ConstructorBinder.bindFinalFields(pojoClass).get(field(pojoClass, "first"));

    assertThat(binding.newArguments()[binding.getParameterIndex()], notNullValue());
  }

  @Test
  public void shouldCreateEachInstanceFromFreshArguments() {
    PojoClass pojoClass = getPojoClass(FinalFieldsAssignedCrosswise.class);
    PojoField first = field(pojoClass, "first");
    ConstructorBinding binding = ConstructorBinder.bindFinalFields(pojoClass).get(first);

    Object firstValue = first.get(binding.newInstance());
    assertThat(firstValue, notNullValue());
    assertThat(first.get(binding.newInstance()), not(firstValue));
  }

  @Test
  public void shouldBuildAnInstanceFromTheArgumentsGiven() {
    PojoClass pojoClass = getPojoClass(FinalFieldsAssignedCrosswise.class);
    PojoField first = field(pojoClass, "first");
    ConstructorBinding binding = ConstructorBinder.bindFinalFields(pojoClass).get(first);

    Object instance = binding.newInstance(new Object[] { "kept", "bound" });

    assertThat(first.get(instance), is((Object) "bound"));
    assertThat(field(pojoClass, "second").get(instance), is((Object) "kept"));
  }

  @Test
  public void shouldNeverWriteFinalFieldsWhileBinding() {
    FinalFieldsWatchedForWrites.reset();
    ConstructorBinder.bindFinalFields(getPojoClass(FinalFieldsWatchedForWrites.class));

    assertThat(FinalFieldsWatchedForWrites.instancesWrittenAfterConstruction(), is(0));
  }

  @Test
  public void aFieldBoundThroughAnotherConstructorIgnoresTheASMRefusal() {
    PojoClass pojoClass = getPojoClass(FinalFieldsWithConstructorsRefusedForASM.class);
    assertThat(parameterIndexOf(ConstructorBinder.bindFinalFields(pojoClass), pojoClass, "name"), is(0));
  }

  @Test
  public void anIntParameterOfARefusedConstructorFailsAnIntegerField() {
    assertGetRefuses("count");
  }

  @Test
  public void aLongParameterOfARefusedConstructorFailsALongField() {
    assertGetRefuses("total");
  }

  @Test
  public void aFieldNoParameterOfARefusedConstructorCouldHoldHasNoBindingAndNoRefusal() {
    PojoClass pojoClass = getPojoClass(FinalFieldsWithConstructorsRefusedForASM.class);
    assertThat(ConstructorBinder.bindFinalFields(pojoClass).get(field(pojoClass, "flag")), nullValue());
  }

  @BeforeClass
  public static void refuseRefusedForWantOfASMAsAMissingASMWould() {
    RandomFactory.addRandomGenerator(new RandomGenerator() {
      public Collection<Class<?>> getTypes() {
        return Collections.<Class<?>>singletonList(RefusedForWantOfASM.class);
      }

      public Object doGenerate(Class<?> type) {
        throw ASM_REFUSAL;
      }
    });
  }

  /**
   * Distinct strings: digits only for the first ones, which toUpperCase leaves unchanged, then with lower case letters.
   */
  private static final class DigitsFirstThenLetters implements RandomGenerator {
    private final int digitsOnly;
    private int drawn;

    DigitsFirstThenLetters(int digitsOnly) {
      this.digitsOnly = digitsOnly;
    }

    public Collection<Class<?>> getTypes() {
      return Collections.<Class<?>>singletonList(String.class);
    }

    public Object doGenerate(Class<?> type) {
      drawn++;
      return drawn <= digitsOnly ? String.valueOf(1000 + drawn) : "value" + drawn;
    }
  }

  private static final ASMNotLoadedException ASM_REFUSAL = ASMNotLoadedException.getInstance("refused for the test");

  private static void assertGetRefuses(String fieldName) {
    PojoClass pojoClass = getPojoClass(FinalFieldsWithConstructorsRefusedForASM.class);
    ConstructorBindings bindings = ConstructorBinder.bindFinalFields(pojoClass);
    try {
      bindings.get(field(pojoClass, fieldName));
    } catch (RuntimeException refused) {
      assertThat(ASMException.findIn(refused), sameInstance(ASM_REFUSAL));
      return;
    }
    throw new AssertionError("Expected the ASM refusal for field " + fieldName);
  }

  private static int parameterIndexOf(ConstructorBindings bindings, PojoClass pojoClass, String fieldName) {
    ConstructorBinding binding = bindings.get(field(pojoClass, fieldName));
    assertThat("No binding for field " + fieldName, binding, notNullValue());
    return binding.getParameterIndex();
  }

  private static PojoField field(PojoClass pojoClass, String name) {
    for (PojoField pojoField : pojoClass.getPojoFields())
      if (pojoField.getName().equals(name))
        return pojoField;
    throw new AssertionError("No field named " + name);
  }
}
