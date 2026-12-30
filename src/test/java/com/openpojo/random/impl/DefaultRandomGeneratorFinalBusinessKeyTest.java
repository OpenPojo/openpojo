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

import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.random.RandomFactory;
import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SerializableTester;
import com.openpojo.validation.test.impl.SetterTester;
import com.openpojo.validation.test.impl.ToStringTester;
import org.junit.Assert;
import org.junit.Test;

import static com.openpojo.reflection.impl.PojoClassFactory.getPojoClass;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.junit.Assert.assertThat;

/**
 * A final business key is never written. A random value whose shortest constructor leaves one null that
 * BusinessIdentity requires is made through the constructor with the most parameters, and when that one does not set
 * it either the failure says how to write a generator.
 */
public class DefaultRandomGeneratorFinalBusinessKeyTest {
  private static final int SEEDS = 64;
  private static final String WRITE_A_GENERATOR = "Write a RandomGenerator that makes one and give it to the validator"
      + " with ValidatorBuilder.withRandomGenerator(..), or register it with RandomFactory.addRandomGenerator(..).";

  @Test
  public void aClassThatHoldsTheTypeInASetAndAsAMapKeyPassesGetterTesterOnEverySeed() {
    assertPassesOnEverySeed(AnOrder.class, new GetterTester());
  }

  @Test
  public void aClassThatHoldsTheTypeInASetAndAsAMapKeyPassesSetterTesterOnEverySeed() {
    assertPassesOnEverySeed(AnOrder.class, new SetterTester());
  }

  @Test
  public void aRandomValueHasItsKeyAndGoesIntoAHashSet() {
    final Set<ASku> skus = new HashSet<ASku>();
    for (int count = 0; count < SEEDS; count++) {
      final ASku sku = RandomFactory.getRandomValue(ASku.class);
      assertThat(sku.getCode(), notNullValue());
      skus.add(sku);
    }
    assertThat("Every random value had the same key", skus.size() > 1, is(true));
  }

  @Test
  public void anOptionalKeyStaysAsTheShortestConstructorLeftIt() {
    final ASkuWithAnOptionalKey sku = RandomFactory.getRandomValue(ASkuWithAnOptionalKey.class);
    assertThat(sku.getCode(), nullValue());
    assertThat(new HashSet<Object>(Collections.singleton(sku)).size(), is(1));
  }

  @Test
  public void anOptionalKeyTheLongestConstructorLeavesNullIsNoFailure() {
    final APerson person = RandomFactory.getRandomValue(APerson.class);
    assertThat(person.getNumber(), notNullValue());
    assertThat(person.getNickname(), nullValue());
  }

  @Test
  public void aCompositeGroupOfWhichTheLongestConstructorSetsOneKeyIsNoFailure() {
    final ABarcode barcode = RandomFactory.getRandomValue(ABarcode.class);
    assertThat(barcode.getEan(), notNullValue());
    assertThat(barcode.getUpc(), nullValue());
    assertThat(new HashSet<Object>(Collections.singleton(barcode)).size(), is(1));
  }

  @Test
  public void aRequiredKeyThatIsNotFinalAndStillNullIsNotThisRulesBusiness() {
    final ANode node = RandomFactory.getRandomValue(ANode.class);
    assertThat("The cycle guard gives a key of the class's own type no value", node.getParent(), nullValue());
  }

  @Test
  public void anOptionalFinalKeyLeftNullDoesNotSendTheValueToTheLongestConstructor() {
    final AnAliasedNode node = RandomFactory.getRandomValue(AnAliasedNode.class);
    assertThat(node.getAlias(), nullValue());
    assertThat(node.getParent(), nullValue());
  }

  @Test
  public void aCompositeGroupOfOptionalFinalKeysLeftNullIsSetThroughTheLongestConstructor() {
    final ALabel label = RandomFactory.getRandomValue(ALabel.class);
    assertThat(label.getEan(), notNullValue());
    assertThat(new HashSet<Object>(Collections.singleton(label)).size(), is(1));
  }

  @Test
  public void aKeyThatIsNotFinalAndStillNullAfterTheLongestConstructorIsNoFailure() {
    final ACategory category = RandomFactory.getRandomValue(ACategory.class);
    assertThat(category.getCode(), notNullValue());
    assertThat(category.getParent(), nullValue());
  }

  @Test
  public void aFinalKeyOfACompositeGroupAnotherKeyFillsStaysAsTheShortestConstructorLeftIt() {
    final AContact contact = RandomFactory.getRandomValue(AContact.class);
    assertThat(contact.getEmail(), nullValue());
    assertThat(contact.getPhone(), notNullValue());
    assertThat(new HashSet<Object>(Collections.singleton(contact)).size(), is(1));
  }

  @Test
  public void anAbstractTypeIsMadeThroughItsLongestConstructorToo() {
    assertThat(RandomFactory.getRandomValue(AnAbstractSku.class).getCode(), notNullValue());
  }

  @Test
  public void aFinalKeyOfTheClasssOwnTypeIsLeftNullByTheCycleGuardAndIsNoFailure() {
    final AFinalNode node = RandomFactory.getRandomValue(AFinalNode.class);
    assertThat("The cycle guard gives the constructor no parent", node.getParent(), nullValue());
  }

  @Test
  public void aFinalKeyWhoseTypeIsBeingMadeFurtherUpIsNoFailure() {
    final ADepartment department = RandomFactory.getRandomValue(ADepartment.class);
    assertThat(department.getManager().getBadge(), notNullValue());
    assertThat("The cycle guard gives the manager no department", department.getManager().getDepartment(), nullValue());
  }

  @Test
  public void classesThatNeedEachOtherThroughFinalKeysPassGetterTesterOnEverySeed() {
    assertPassesOnEverySeed(AFinalNode.class, new GetterTester());
    assertPassesOnEverySeed(AnEmployee.class, new GetterTester());
    assertPassesOnEverySeed(ADepartment.class, new GetterTester());
  }

  @Test
  public void aFinalKeyThatHasItsValueDoesNotSendTheValueToTheLongestConstructor() {
    final ANamedNode node = RandomFactory.getRandomValue(ANamedNode.class);
    assertThat(node.getName(), is("named"));
    assertThat(node.getParent(), nullValue());
  }

  @Test
  public void aClassWithNoBusinessKeyIsMadeByItsShortestConstructor() {
    assertThat(RandomFactory.getRandomValue(AnOrder.class).getItems(), nullValue());
  }

  @Test
  public void aTypeWhoseShortestConstructorSetsItsKeyIsStillMadeThroughIt() {
    final ASkuThatNumbersItself sku = RandomFactory.getRandomValue(ASkuThatNumbersItself.class);
    assertThat(sku.getCode(), is("numbered"));
    assertThat(sku.getDescription(), nullValue());
  }

  @Test
  public void aKeyThatIsNotFinalIsStillWrittenAfterTheShortestConstructor() {
    final ASkuWithAKeyThatIsNotFinal sku = RandomFactory.getRandomValue(ASkuWithAKeyThatIsNotFinal.class);
    assertThat(sku.getCode(), notNullValue());
    assertThat(sku.getDescription(), nullValue());
  }

  @Test
  public void aLongestConstructorThatRefusesRandomValuesFailsWithInstructions() {
    try {
      RandomFactory.getRandomValue(ACheckedSku.class);
    } catch (ReflectionException failure) {
      assertThat(failure.getMessage(), containsString("OpenPojo cannot make a [" + ACheckedSku.class.getName()
          + "] with its business keys set: its constructor with the most parameters could not be called with random"
          + " values, ["));
      assertThat(failure.getMessage(), containsString("threw java.lang.IllegalArgumentException: not a code: "));
      assertThat(failure.getMessage(), containsString("]. " + WRITE_A_GENERATOR));
      assertThat(failure.getCause(), instanceOf(ReflectionException.class));
      return;
    }
    Assert.fail("A random value was made though its constructor refuses random values");
  }

  @Test
  public void aLongestConstructorThatRunsOutOfMemoryFailsWithInstructions() {
    try {
      RandomFactory.getRandomValue(ASkuTooLargeToMake.class);
    } catch (ReflectionException failure) {
      assertThat(failure.getMessage(), containsString("OpenPojo cannot make a [" + ASkuTooLargeToMake.class.getName()
          + "] with its business keys set: its constructor with the most parameters could not be called with random"
          + " values, [java.lang.OutOfMemoryError: Java heap space]. " + WRITE_A_GENERATOR));
      assertThat("An error in the cause chain would stop a validator's run", failure.getCause(), nullValue());
      return;
    }
    Assert.fail("A random value was made though its constructor runs out of memory");
  }

  @Test
  public void aValidatorsRunFailsWithTheInstructionsNotWithTheOutOfMemoryError() {
    try {
      ValidatorBuilder.create().with(new GetterTester()).build()
          .validate(getPojoClass(AListOfSkusTooLargeToMake.class));
    } catch (ReflectionException failure) {
      assertThat(failure.getMessage(), containsString("[java.lang.OutOfMemoryError: Java heap space]. "
          + WRITE_A_GENERATOR));
      return;
    }
    Assert.fail("A class passed though no value could be made for its field");
  }

  @Test
  public void aLongestConstructorThatLeavesTheKeyNullFailsWithInstructions() {
    try {
      RandomFactory.getRandomValue(ASkuWhoseLongestConstructorSkipsTheKey.class);
    } catch (ReflectionException failure) {
      assertThat(failure.getMessage(), containsString("OpenPojo cannot make a ["
          + ASkuWhoseLongestConstructorSkipsTheKey.class.getName() + "] with its business keys set: its constructor"
          + " with the most parameters leaves it without one, [Field required and can't be null ["));
      assertThat(failure.getMessage(), containsString(ASkuWhoseLongestConstructorSkipsTheKey.class.getName()
          + ".code]]]. " + WRITE_A_GENERATOR));
      return;
    }
    Assert.fail("A random value was made with a null business key");
  }

  @Test
  public void theFailureNamesTheKeyTheLongestConstructorLeavesNull() {
    try {
      RandomFactory.getRandomValue(ASkuWithTwoKeys.class);
    } catch (ReflectionException failure) {
      assertThat(failure.getMessage(), containsString("leaves it without one, [Field required and can't be null ["));
      assertThat(failure.getMessage(), containsString(ASkuWithTwoKeys.class.getName() + ".batch]]]. "));
      return;
    }
    Assert.fail("A random value was made with a null business key");
  }

  @Test
  public void aClassThatHoldsSuchATypeInAListFailsWithTheSameInstructions() {
    try {
      ValidatorBuilder.create().with(new GetterTester()).build().validate(getPojoClass(AListOfCheckedSkus.class));
    } catch (ReflectionException failure) {
      assertThat(failure.getMessage(), containsString("OpenPojo cannot make a [" + ACheckedSku.class.getName()
          + "] with its business keys set"));
      assertThat(failure.getMessage(), containsString(WRITE_A_GENERATOR));
      return;
    }
    Assert.fail("A class passed though no value could be made for its field");
  }

  @Test
  public void theTestersThatAskForARandomValueOfTheClassUnderTestFailWithTheSameInstructions() {
    for (final Tester tester : new Tester[] { new ToStringTester(), new SerializableTester() }) {
      try {
        ValidatorBuilder.create().with(tester).build().validate(getPojoClass(ACheckedSku.class));
      } catch (ReflectionException failure) {
        assertThat(failure.getMessage(), containsString("OpenPojo cannot make a [" + ACheckedSku.class.getName()
            + "] with its business keys set"));
        continue;
      }
      Assert.fail(tester.getClass().getSimpleName() + " passed a class no random value can be made of");
    }
  }

  @Test
  public void theGeneratorTheFailureAsksForGetsTheRunPastIt() {
    for (final Tester tester : new Tester[] { new GetterTester(), new SetterTester() })
      for (final Class<?> holder : new Class<?>[] { ASetOfCheckedSkus.class, AListOfCheckedSkus.class })
        assertPassesOnEverySeedWithTheGenerator(holder, tester);
    assertPassesOnEverySeedWithTheGenerator(ACheckedSku.class, new ToStringTester());
    assertPassesOnEverySeedWithTheGenerator(ACheckedSku.class, new SerializableTester());
  }

  private static void assertPassesOnEverySeedWithTheGenerator(final Class<?> type, final Tester tester) {
    for (int seed = 1; seed <= SEEDS; seed++)
      ValidatorBuilder.create().with(tester).withSeed(seed).withRandomGenerator(new CheckedSkuGenerator())
          .build().validate(getPojoClass(type));
  }

  private static void assertPassesOnEverySeed(final Class<?> type, final Tester tester) {
    for (int seed = 1; seed <= SEEDS; seed++)
      ValidatorBuilder.create().with(tester).withSeed(seed).build().validate(getPojoClass(type));
  }

  public static class CheckedSkuGenerator implements RandomGenerator {
    public Collection<Class<?>> getTypes() {
      return Collections.<Class<?>>singletonList(ACheckedSku.class);
    }

    public Object doGenerate(final Class<?> type) {
      return new ACheckedSku("SKU-" + (1000 + Math.abs(RandomFactory.getRandomValue(Short.class) % 9000)));
    }
  }

  /**
   * Its optional final key may stay null, so nothing here is for a constructor to set, though the key of its own type
   * stays null and no constructor could give it one.
   */
  public static class AnAliasedNode {
    @BusinessKey(required = false)
    private final String alias;
    @BusinessKey
    private AnAliasedNode parent;

    public AnAliasedNode() {
      alias = null;
    }

    public AnAliasedNode(final String alias, final AnAliasedNode parent) {
      this.alias = alias;
      this.parent = parent;
    }

    public String getAlias() {
      return alias;
    }

    public AnAliasedNode getParent() {
      return parent;
    }
  }

  /** Its one constructor sets the key, from the null the cycle guard gives for a type that is being made. */
  public static class AFinalNode {
    @BusinessKey
    private final AFinalNode parent;

    public AFinalNode(final AFinalNode parent) {
      this.parent = parent;
    }

    public AFinalNode getParent() {
      return parent;
    }
  }

  /** A department needs an employee, whose final key is its department. */
  public static class ADepartment {
    private final AnEmployee manager;

    public ADepartment(final AnEmployee manager) {
      this.manager = manager;
    }

    public AnEmployee getManager() {
      return manager;
    }
  }

  public static class AnEmployee {
    @BusinessKey
    private final ADepartment department;
    @BusinessKey
    private final String badge;

    public AnEmployee(final ADepartment department, final String badge) {
      this.department = department;
      this.badge = badge;
    }

    public ADepartment getDepartment() {
      return department;
    }

    public String getBadge() {
      return badge;
    }
  }

  /** The longest constructor sets the final key; the key of its own type is not final and nothing here mends it. */
  public static class ACategory {
    @BusinessKey
    private final String code;
    @BusinessKey
    private ACategory parent;

    public ACategory() {
      code = null;
    }

    public ACategory(final String code) {
      this.code = code;
    }

    public String getCode() {
      return code;
    }

    public ACategory getParent() {
      return parent;
    }
  }

  /** InstanceFactory writes the phone, which is not final, and one key of a composite group is enough. */
  public static class AContact {
    @BusinessKey(composite = true)
    private final String email;
    @BusinessKey(composite = true)
    private String phone;

    public AContact() {
      email = null;
    }

    public AContact(final String email, final String phone) {
      this.email = email;
      this.phone = phone;
    }

    public String getEmail() {
      return email;
    }

    public String getPhone() {
      return phone;
    }

    @Override
    public boolean equals(final Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  public abstract static class AnAbstractSku {
    @BusinessKey
    private final String code;

    protected AnAbstractSku() {
      code = null;
    }

    protected AnAbstractSku(final String code) {
      this.code = code;
    }

    public String getCode() {
      return code;
    }

    public abstract String describe();
  }

  /** A composite group needs one of its keys, whatever "required" says on each. */
  public static class ALabel {
    @BusinessKey(composite = true, required = false)
    private final String ean;
    @BusinessKey(composite = true, required = false)
    private final String upc;

    protected ALabel() {
      this(null, null);
    }

    public ALabel(final String ean, final String upc) {
      this.ean = ean;
      this.upc = upc;
    }

    public String getEan() {
      return ean;
    }

    public String getUpc() {
      return upc;
    }

    @Override
    public boolean equals(final Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  /**
   * Its final key has a value, so nothing here is for a constructor to set, though the key of its own type stays null
   * and no constructor could give it one.
   */
  public static class ANamedNode {
    @BusinessKey
    private final String name;
    @BusinessKey
    private ANamedNode parent;

    public ANamedNode() {
      name = "named";
    }

    public ANamedNode(final String name, final ANamedNode parent) {
      this.name = name;
      this.parent = parent;
    }

    public String getName() {
      return name;
    }

    public ANamedNode getParent() {
      return parent;
    }
  }

  /** The class of the issue: a no-argument constructor, as a JSON or persistence library needs, leaves the key null. */
  public static class ASku {
    @BusinessKey
    private final String code;

    protected ASku() {
      code = null;
    }

    public ASku(final String code) {
      this.code = code;
    }

    public String getCode() {
      return code;
    }

    @Override
    public boolean equals(final Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  public static class AnOrder {
    private Set<ASku> items;
    private Map<ASku, Integer> quantities;

    public Set<ASku> getItems() {
      return items;
    }

    public void setItems(final Set<ASku> items) {
      this.items = items;
    }

    public Map<ASku, Integer> getQuantities() {
      return quantities;
    }

    public void setQuantities(final Map<ASku, Integer> quantities) {
      this.quantities = quantities;
    }
  }

  /** BusinessIdentity takes it with its key null, so the shortest constructor's instance is the value. */
  public static class ASkuWithAnOptionalKey {
    @BusinessKey(required = false)
    private final String code;

    protected ASkuWithAnOptionalKey() {
      code = null;
    }

    public ASkuWithAnOptionalKey(final String code) {
      this.code = code;
    }

    public String getCode() {
      return code;
    }

    @Override
    public boolean equals(final Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  /** The longest constructor sets the required key and leaves the optional one null. */
  public static class APerson {
    @BusinessKey
    private final String number;
    @BusinessKey(required = false)
    private final String nickname;

    protected APerson() {
      this(null);
    }

    public APerson(final String number) {
      this.number = number;
      this.nickname = null;
    }

    public String getNumber() {
      return number;
    }

    public String getNickname() {
      return nickname;
    }
  }

  /** One key of a composite group is enough for BusinessIdentity. */
  public static class ABarcode {
    @BusinessKey(composite = true)
    private final String ean;
    @BusinessKey(composite = true)
    private final String upc;

    protected ABarcode() {
      this(null);
    }

    public ABarcode(final String ean) {
      this.ean = ean;
      this.upc = null;
    }

    public String getEan() {
      return ean;
    }

    public String getUpc() {
      return upc;
    }

    @Override
    public boolean equals(final Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }
  }

  /** Its key is of its own type and not final: InstanceFactory asks for a value and the cycle guard gives null. */
  public static class ANode {
    @BusinessKey
    private ANode parent;

    public ANode getParent() {
      return parent;
    }

    public void setParent(final ANode parent) {
      this.parent = parent;
    }
  }

  /** Its shortest constructor sets the key, so the longer one is not needed: the description stays null. */
  public static class ASkuThatNumbersItself {
    @BusinessKey
    private final String code;
    private final String description;

    public ASkuThatNumbersItself() {
      code = "numbered";
      description = null;
    }

    public ASkuThatNumbersItself(final String code, final String description) {
      this.code = code;
      this.description = description;
    }

    public String getCode() {
      return code;
    }

    public String getDescription() {
      return description;
    }
  }

  /** InstanceFactory writes a key that is not final after the shortest constructor: the description stays null. */
  public static class ASkuWithAKeyThatIsNotFinal {
    @BusinessKey
    private String code;
    private final String description;

    public ASkuWithAKeyThatIsNotFinal() {
      description = null;
    }

    public ASkuWithAKeyThatIsNotFinal(final String code, final String description) {
      this.code = code;
      this.description = description;
    }

    public String getCode() {
      return code;
    }

    public String getDescription() {
      return description;
    }
  }

  /** Its longer constructor takes no random text. */
  public static class ACheckedSku implements Serializable {
    private static final long serialVersionUID = 1L;
    @BusinessKey
    private final String code;

    protected ACheckedSku() {
      code = null;
    }

    public ACheckedSku(final String code) {
      if (code == null || !code.matches("SKU-[0-9]{4}"))
        throw new IllegalArgumentException("not a code: " + code);
      this.code = code;
    }

    public String getCode() {
      return code;
    }

    @Override
    public boolean equals(final Object other) {
      return BusinessIdentity.areEqual(this, other);
    }

    @Override
    public int hashCode() {
      return BusinessIdentity.getHashCode(this);
    }

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  /** Its longer constructor stands for one that allocates by a random size: it throws what such an allocation does. */
  public static class ASkuTooLargeToMake {
    @BusinessKey
    private final String code;

    protected ASkuTooLargeToMake() {
      code = null;
    }

    public ASkuTooLargeToMake(final String code, final int size) {
      throw new OutOfMemoryError("Java heap space");
    }

    public String getCode() {
      return code;
    }
  }

  public static class AListOfSkusTooLargeToMake {
    private List<ASkuTooLargeToMake> items;

    public List<ASkuTooLargeToMake> getItems() {
      return items;
    }

    public void setItems(final List<ASkuTooLargeToMake> items) {
      this.items = items;
    }
  }

  public static class ASetOfCheckedSkus {
    private Set<ACheckedSku> items;

    public Set<ACheckedSku> getItems() {
      return items;
    }

    public void setItems(final Set<ACheckedSku> items) {
      this.items = items;
    }
  }

  public static class AListOfCheckedSkus {
    private List<ACheckedSku> items;

    public List<ACheckedSku> getItems() {
      return items;
    }

    public void setItems(final List<ACheckedSku> items) {
      this.items = items;
    }
  }

  /** The constructor with the most parameters is not the one that takes the key. */
  public static class ASkuWhoseLongestConstructorSkipsTheKey {
    @BusinessKey
    private final String code;
    private final int quantity;
    private final String note;

    protected ASkuWhoseLongestConstructorSkipsTheKey() {
      this(null);
    }

    public ASkuWhoseLongestConstructorSkipsTheKey(final String code) {
      this.code = code;
      this.quantity = 0;
      this.note = null;
    }

    public ASkuWhoseLongestConstructorSkipsTheKey(final int quantity, final String note) {
      this.code = null;
      this.quantity = quantity;
      this.note = note;
    }

    public String getCode() {
      return code;
    }

    public int getQuantity() {
      return quantity;
    }

    public String getNote() {
      return note;
    }
  }

  /** The shortest constructor leaves both keys null, the longest sets the first alone. */
  public static class ASkuWithTwoKeys {
    @BusinessKey
    private final String code;
    @BusinessKey
    private final String batch;

    protected ASkuWithTwoKeys() {
      this(null);
    }

    public ASkuWithTwoKeys(final String code) {
      this.code = code;
      this.batch = null;
    }

    public String getCode() {
      return code;
    }

    public String getBatch() {
      return batch;
    }
  }
}
