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

package com.openpojo.business.internal.utils;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import com.openpojo.business.BusinessIdentity;
import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.exception.BusinessException;
import com.openpojo.business.identity.IdentityHandler;
import com.openpojo.business.identity.impl.DefaultIdentityHandler;
import com.openpojo.business.sampleclasses.SelfReferring;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * The one pass gives what the built-in handler gives when it validates and then hashes or compares (#288): the same
 * hash codes and results, and the same errors in the same order. The built-in handler's own calls are the reference.
 */
public class OnePassIdentityTest {
  private static final IdentityHandler BUILT_IN = DefaultIdentityHandler.getInstance();

  @Test
  public void theHashCodeIsTheBuiltInHandlersForEveryKindOfKey() {
    for (Object object : validObjects())
      Assert.assertEquals(object.toString(), BUILT_IN.generateHashCode(object), OnePassIdentity.getHashCode(object));
  }

  @Test
  public void theEqualityIsTheBuiltInHandlersForEveryKindOfKey() {
    List<Object> objects = validObjects();
    List<Object> copies = validObjects();
    for (Object first : objects)
      for (Object second : copies)
        if (first.getClass() == second.getClass())
          Assert.assertEquals(first + " and " + second, BUILT_IN.areEqual(first, second),
              OnePassIdentity.areEqual(first, second));
  }

  @Test
  public void objectsThatDifferOnlyInTheCaseOfACaseInsensitiveKeyAreEqualAndHashTheSame() {
    Required first = new Required("id", "Name", 1);
    Required second = new Required("id", "nAME", 1);
    Assert.assertTrue(OnePassIdentity.areEqual(first, second));
    Assert.assertEquals(OnePassIdentity.getHashCode(first), OnePassIdentity.getHashCode(second));
    Assert.assertFalse(OnePassIdentity.areEqual(first, new Required("ID", "Name", 1)));
  }

  @Test
  public void objectsThatDifferOnlyInAnInheritedKeyAreNotEqual() {
    Assert.assertTrue(OnePassIdentity.areEqual(new Child("parent", "child"), new Child("parent", "child")));
    Assert.assertFalse(OnePassIdentity.areEqual(new Child("parent", "child"), new Child("other", "child")));
  }

  @Test
  public void aNullObjectHasNoHashCode() {
    Throwable thrown = thrownBy(() -> OnePassIdentity.getHashCode(null));
    assertThat(thrown, instanceOf(BusinessException.class));
    Assert.assertEquals("null parameter passed object=[null]", thrown.getMessage());
  }

  @Test
  public void anObjectWithNoKeysIsRefused() {
    for (Object keyless : Arrays.<Object>asList(new NoKeys(), new NoKeysEither(), "text", new int[1])) {
      String noKeys = "No business Keys defined on class=[" + keyless.getClass() + "]";
      assertValidationError(noKeys, keyless, () -> OnePassIdentity.getHashCode(keyless));
      assertValidationError(noKeys, keyless, () -> OnePassIdentity.areEqual(keyless, keyless));
    }
    NoKeys first = new NoKeys();
    NoKeys second = new NoKeys();
    assertValidationError("No business Keys", first, () -> OnePassIdentity.areEqual(first, second));
  }

  @Test
  public void aMissingRequiredKeyIsRefused() {
    Required missing = new Required("id", "name", null);
    assertValidationError("Field required and can't be null", missing, () -> OnePassIdentity.getHashCode(missing));
    assertValidationError("isRequired=true", missing, () -> OnePassIdentity.areEqual(missing, missing));
    assertValidationError("number", missing,
        () -> OnePassIdentity.areEqual(new Required("id", "name", 1), missing));
    assertValidationError("number", missing,
        () -> OnePassIdentity.areEqual(missing, new Required("id", "name", 1)));
  }

  @Test
  public void aMissingRequiredKeyIsRefusedAfterAnEarlierKeyAlreadyDiffers() {
    Required missing = new Required("other", "name", null);
    assertValidationError("number", missing, () -> OnePassIdentity.areEqual(new Required("id", "name", 1), missing));
  }

  @Test
  public void theFirstObjectsErrorComesFirstWhenBothAreInvalid() {
    Required noId = new Required(null, "name", 1);
    Required noNumber = new Required("id", "name", null);
    assertValidationError("id", noId, () -> OnePassIdentity.areEqual(noId, noNumber));
    assertValidationError("number", noNumber, () -> OnePassIdentity.areEqual(noNumber, noId));
  }

  @Test
  public void theFirstMissingKeyIsTheOneReported() {
    Required neither = new Required(null, "name", null);
    assertValidationError("id", neither, () -> OnePassIdentity.getHashCode(neither));
    assertValidationError("id", neither, () -> OnePassIdentity.areEqual(new Required("id", "name", 1), neither));
  }

  @Test
  public void aCompositeGroupNeedsOneKeyPopulatedInEachObject() {
    Composite none = new Composite("id", null, null);
    String unpopulated = "Non of the fields in the composite group were populated";
    assertValidationError(unpopulated, none, () -> OnePassIdentity.getHashCode(none));
    assertValidationError(unpopulated, none, () -> OnePassIdentity.areEqual(none, none));
    assertValidationError(unpopulated, none, () -> OnePassIdentity.areEqual(new Composite("id", "a", null), none));
    assertValidationError(unpopulated, none, () -> OnePassIdentity.areEqual(none, new Composite("id", null, "b")));
    assertValidationError(unpopulated, none, () -> OnePassIdentity.areEqual(new Composite("x", "a", null), none));

    Assert.assertTrue(OnePassIdentity.areEqual(new Composite("id", "a", null), new Composite("id", "a", null)));
    Assert.assertFalse(OnePassIdentity.areEqual(new Composite("id", "a", null), new Composite("id", null, "a")));
  }

  @Test
  public void aMissingRequiredKeyComesBeforeAnUnpopulatedCompositeGroup() {
    Composite neither = new Composite(null, null, null);
    assertValidationError("id", neither, () -> OnePassIdentity.getHashCode(neither));
    assertValidationError("id", neither, () -> OnePassIdentity.areEqual(neither, new Composite("id", "a", "b")));
  }

  @Test
  public void aMissingInheritedKeyIsRefused() {
    Child orphan = new Child(null, "child");
    assertValidationError("parentKey", orphan, () -> OnePassIdentity.getHashCode(orphan));
    assertValidationError("parentKey", orphan, () -> OnePassIdentity.areEqual(new Child("parent", "child"), orphan));
  }

  @Test
  public void theSameInstanceIsEqualWithoutComparingItsKeys() {
    Counted key = new Counted();
    Throwing valid = new Throwing(key, "required");
    Assert.assertTrue(OnePassIdentity.areEqual(valid, valid));
    Assert.assertEquals(0, key.equalsCalls);
    Assert.assertEquals(0, key.hashCodeCalls);
  }

  @Test
  public void theSameInstanceIsStillValidated() {
    Throwing invalid = new Throwing(new Counted(), null);
    assertValidationError("required", invalid, () -> OnePassIdentity.areEqual(invalid, invalid));
  }

  @Test
  public void eachKeyIsHashedAndComparedOnce() {
    Counted first = new Counted();
    Counted second = new Counted();
    OnePassIdentity.getHashCode(new Throwing(first, "required"));
    Assert.assertEquals(1, first.hashCodeCalls);

    Assert.assertTrue(OnePassIdentity.areEqual(new Throwing(first, "required"), new Throwing(second, "required")));
    Assert.assertEquals(1, first.equalsCalls + second.equalsCalls);
  }

  @Test
  public void eachKeyOfACompositeGroupIsHashedAndComparedOnce() {
    Counted first = new Counted();
    Counted second = new Counted();
    Assert.assertEquals(BUILT_IN.generateHashCode(new Composite("id", first, null)),
        OnePassIdentity.getHashCode(new Composite("id", first, null)));
    Assert.assertEquals("The built-in handler's call and the pass's", 2, first.hashCodeCalls);

    Assert.assertTrue(OnePassIdentity.areEqual(new Composite("id", first, null), new Composite("id", second, null)));
    Assert.assertEquals(1, first.equalsCalls + second.equalsCalls);
  }

  @Test
  public void keysAfterTheFirstDifferenceAreNotCompared() {
    Counted later = new Counted();
    Assert.assertFalse(OnePassIdentity.areEqual(new Throwing("a", later, "required"), new Throwing("b", later, "x")));
    Assert.assertEquals(0, later.equalsCalls);
  }

  @Test
  public void whatAKeysHashCodeThrowsComesOutAsItIs() {
    for (Throwable failure : failures()) {
      Object valid = new Throwing(new Bomb(failure), "required");
      Assert.assertSame(failure, thrownBy(() -> OnePassIdentity.getHashCode(valid)));
      Assert.assertSame(failure, thrownBy(() -> BusinessIdentity.getHashCode(valid)));
    }
  }

  @Test
  public void whatAKeysEqualsThrowsComesOutAsItIs() {
    for (Throwable failure : failures()) {
      Object first = new Throwing(new Bomb(failure), "required");
      Object second = new Throwing(new Bomb(failure), "required");
      Assert.assertSame(failure, thrownBy(() -> OnePassIdentity.areEqual(first, second)));
      Assert.assertSame(failure, thrownBy(() -> BusinessIdentity.areEqual(first, second)));
    }
  }

  /**
   * The behaviour difference the CHANGELOG notes: the key's own code runs before the missing key is found, and the
   * missing key is still what is reported.
   */
  @Test
  public void aMissingKeyAfterAKeyWhoseHashCodeThrowsIsWhatIsReported() {
    for (Throwable failure : failures()) {
      Bomb bomb = new Bomb(failure);
      Throwing invalid = new Throwing(bomb, null);
      assertValidationError("required", invalid, () -> OnePassIdentity.getHashCode(invalid));
      Assert.assertEquals(1, bomb.calls);
      assertValidationError("required", invalid, () -> BusinessIdentity.getHashCode(invalid));
      Assert.assertEquals("BusinessIdentity takes the one pass", 2, bomb.calls);
    }
  }

  @Test
  public void aMissingKeyAfterAKeyWhoseEqualsThrowsIsWhatIsReported() {
    for (Throwable failure : failures()) {
      Throwing valid = new Throwing(new Bomb(failure), "required");
      Throwing invalid = new Throwing(new Bomb(failure), null);
      assertValidationError("required", invalid, () -> OnePassIdentity.areEqual(valid, invalid));
      assertValidationError("required", invalid, () -> OnePassIdentity.areEqual(invalid, valid));
    }
    Bomb bomb = new Bomb(new IllegalStateException("runtime"));
    Throwing invalid = new Throwing(bomb, null);
    Throwing valid = new Throwing(new Counted(), "x");
    assertValidationError("required", invalid, () -> BusinessIdentity.areEqual(invalid, valid));
    Assert.assertEquals("BusinessIdentity takes the one pass", 1, bomb.calls);
  }

  @Test
  public void anObjectThatReachesItselfThroughItsKeysOverflowsTheStack() {
    SelfReferring first = new SelfReferring("name");
    SelfReferring second = new SelfReferring("name");
    assertThat(thrownBy(() -> OnePassIdentity.getHashCode(first)), instanceOf(StackOverflowError.class));
    assertThat(thrownBy(() -> OnePassIdentity.areEqual(first, second)), instanceOf(StackOverflowError.class));
    Assert.assertTrue("The same instance is equal without its keys compared", OnePassIdentity.areEqual(first, first));
  }

  /**
   * The built-in handler finds the missing key before it hashes or compares, so it never recurses. The one pass
   * recurses until the stack overflows, and then each call on the way back checks its object and reports the key.
   */
  @Test
  public void anObjectThatReachesItselfAndMissesAKeyIsRefused() {
    SelfReferring invalid = new SelfReferring(null);
    assertValidationError("name", invalid, () -> OnePassIdentity.getHashCode(invalid));
    assertValidationError("name", invalid, () -> OnePassIdentity.areEqual(new SelfReferring("name"), invalid));
    assertValidationError("name", invalid, () -> OnePassIdentity.areEqual(invalid, new SelfReferring("name")));
  }

  /**
   * The pass reads the composite group before the key whose code fills it in, so it hands over to the built-in handler,
   * which finds the group filled in by then. The built-in handler alone validates first, and would refuse the object.
   */
  @Test
  public void aKeyThatFillsInItsObjectWhileThePassRunsLeavesTheAnswerToTheBuiltInHandler() {
    FillsItself hashed = new FillsItself(null, "filled");
    int hashCode = OnePassIdentity.getHashCode(hashed);
    Assert.assertEquals("filled", hashed.part);
    Assert.assertEquals(BUILT_IN.generateHashCode(hashed), hashCode);

    Assert.assertTrue(OnePassIdentity.areEqual(new FillsItself(null, "x"), new FillsItself(null, "x")));
    Assert.assertFalse(OnePassIdentity.areEqual(new FillsItself(null, "x"), new FillsItself(null, "y")));
  }

  /**
   * The pass reads the key whose code fills in a required key before it reads that key, so it finds the key filled in
   * and answers itself, as the built-in handler does once the key is filled in. The built-in handler alone validates
   * first, and refuses the object.
   */
  @Test
  public void aKeyThatFillsInALaterRequiredKeyWhileThePassRunsGetsTheAnswerOfTheFilledInObject() {
    FillsALaterKey unfilled = new FillsALaterKey("x");
    assertThat(thrownBy(() -> BUILT_IN.validate(unfilled)).getMessage(), containsString("Field required"));

    FillsALaterKey hashed = new FillsALaterKey("filled");
    int hashCode = OnePassIdentity.getHashCode(hashed);
    Assert.assertEquals("filled", hashed.name);
    Assert.assertEquals(BUILT_IN.generateHashCode(hashed), hashCode);

    for (Object fill : new Object[] { "x", "y" }) {
      FillsALaterKey first = new FillsALaterKey("x");
      FillsALaterKey second = new FillsALaterKey(fill);
      boolean equal = OnePassIdentity.areEqual(first, second);
      Assert.assertEquals("x", first.name);
      Assert.assertEquals(fill, second.name);
      Assert.assertEquals(BUILT_IN.areEqual(first, second), equal);
    }
  }

  private static List<Throwable> failures() {
    return Arrays.<Throwable>asList(new IllegalStateException("runtime"), new AssertionError("error"),
        new IOException("checked"), new StackOverflowError());
  }

  private static List<Object> validObjects() {
    return Arrays.<Object>asList(
        new Required("id", "Name", 1), new Required("id", "NAME", 1), new Required("other", "name", 2),
        new AllOptional(null, null, null), new AllOptional("a", "B", 3), new AllOptional("a", "b", null),
        new Composite("id", "a", null), new Composite("id", null, "B"), new Composite("id", "A", "b"),
        new Child("parent", "child"), new Child("parent", "CHILD"), new GrandChild("parent", "child"),
        new WithArrays(new String[] { "a", "B" }, new int[] { 1, 2 }, new Object[] { "x", new String[] { "Y" } }),
        new WithArrays(new String[] { "A", "b" }, new int[] { 1, 2 }, new Object[] { "X", new String[] { "y" } }),
        new WithArrays(new String[] { "A" }, null, new Object[] { null, 'c' }),
        new Primitives(1, true, 'a', 2.5), new Primitives(1, true, 'A', 2.5), new Primitives(0, false, 'b', -0.0));
  }

  /**
   * Asserts that the call throws what validating the object throws, and that its message says what it should.
   */
  private static void assertValidationError(String says, Object invalid, Runnable call) {
    Throwable expected = thrownBy(() -> BUILT_IN.validate(invalid));
    Throwable actual = thrownBy(call);
    Assert.assertEquals(actual.toString(), BusinessException.class, actual.getClass());
    Assert.assertEquals(expected.getMessage(), actual.getMessage());
    assertThat(actual.getMessage(), containsString(says));
  }

  private static Throwable thrownBy(Runnable call) {
    try {
      call.run();
    } catch (Throwable thrown) {
      return thrown;
    }
    Assert.fail("The call threw nothing");
    return null;
  }

  @SuppressWarnings("unchecked")
  private static <T extends Throwable> RuntimeException sneak(Throwable thrown) throws T {
    throw (T) thrown;
  }

  private static class Required {
    @BusinessKey
    private final String id;
    @BusinessKey(caseSensitive = false)
    private final String name;
    @BusinessKey
    private final Integer number;
    private final String notAKey = "not a key";

    Required(String id, String name, Integer number) {
      this.id = id;
      this.name = name;
      this.number = number;
    }

    @Override
    public String toString() {
      return "Required " + id + " " + name + " " + number + " " + notAKey;
    }
  }

  private static class AllOptional {
    @BusinessKey(required = false)
    private final String first;
    @BusinessKey(required = false, caseSensitive = false)
    private final String second;
    @BusinessKey(required = false)
    private final Integer third;

    AllOptional(String first, String second, Integer third) {
      this.first = first;
      this.second = second;
      this.third = third;
    }

    @Override
    public String toString() {
      return "AllOptional " + first + " " + second + " " + third;
    }
  }

  private static class Composite {
    @BusinessKey
    private final String id;
    @BusinessKey(composite = true)
    private final Object partOne;
    @BusinessKey(composite = true, caseSensitive = false)
    private final String partTwo;

    Composite(String id, Object partOne, String partTwo) {
      this.id = id;
      this.partOne = partOne;
      this.partTwo = partTwo;
    }

    @Override
    public String toString() {
      return "Composite " + id + " " + partOne + " " + partTwo;
    }
  }

  private static class Parent {
    @BusinessKey
    private final String parentKey;

    Parent(String parentKey) {
      this.parentKey = parentKey;
    }
  }

  private static class Child extends Parent {
    @BusinessKey(caseSensitive = false)
    private final String childKey;

    Child(String parentKey, String childKey) {
      super(parentKey);
      this.childKey = childKey;
    }

    @Override
    public String toString() {
      return getClass().getSimpleName() + " " + childKey;
    }
  }

  private static class GrandChild extends Child {
    GrandChild(String parentKey, String childKey) {
      super(parentKey, childKey);
    }
  }

  private static class WithArrays {
    @BusinessKey(caseSensitive = false)
    private final String[] texts;
    @BusinessKey(required = false)
    private final int[] numbers;
    @BusinessKey(required = false, caseSensitive = false)
    private final Object[] nested;

    WithArrays(String[] texts, int[] numbers, Object[] nested) {
      this.texts = texts;
      this.numbers = numbers;
      this.nested = nested;
    }

    @Override
    public String toString() {
      return "WithArrays " + Arrays.deepToString(texts) + " " + Arrays.toString(numbers) + " "
          + Arrays.deepToString(nested);
    }
  }

  private static class Primitives {
    @BusinessKey
    private final int number;
    @BusinessKey
    private final boolean flag;
    @BusinessKey(caseSensitive = false)
    private final char letter;
    @BusinessKey(composite = true)
    private final double fraction;

    Primitives(int number, boolean flag, char letter, double fraction) {
      this.number = number;
      this.flag = flag;
      this.letter = letter;
      this.fraction = fraction;
    }

    @Override
    public String toString() {
      return "Primitives " + number + " " + flag + " " + letter + " " + fraction;
    }
  }

  private static class NoKeys {
    private String notAKey;
  }

  private static class NoKeysEither extends NoKeys {
    private String norThis;
  }

  /**
   * A key whose own code throws or counts its calls, then a required key that may be missing.
   */
  private static class Throwing {
    @BusinessKey(required = false)
    private final Object differing;
    @BusinessKey(required = false)
    private final Object first;
    @BusinessKey
    private final String required;

    Throwing(Object first, String required) {
      this("same", first, required);
    }

    Throwing(Object differing, Object first, String required) {
      this.differing = differing;
      this.first = first;
      this.required = required;
    }
  }

  private static class Counted {
    private int hashCodeCalls;
    private int equalsCalls;

    @Override
    public int hashCode() {
      hashCodeCalls++;
      return 1;
    }

    @Override
    public boolean equals(Object other) {
      equalsCalls++;
      return other instanceof Counted;
    }
  }

  private static class Bomb {
    private final Throwable failure;
    private int calls;

    Bomb(Throwable failure) {
      this.failure = failure;
    }

    @Override
    public int hashCode() {
      calls++;
      throw OnePassIdentityTest.<RuntimeException>sneak(failure);
    }

    @Override
    public boolean equals(Object other) {
      calls++;
      throw OnePassIdentityTest.<RuntimeException>sneak(failure);
    }
  }

  private static class FillsItself {
    @BusinessKey(composite = true)
    private Object part;
    @BusinessKey
    private final Filler filler;

    FillsItself(Object part, Object fill) {
      this.part = part;
      filler = new Filler(this, fill);
    }
  }

  /**
   * Fills in its owner's composite group when its hashCode runs, and both owners' when its equals runs.
   */
  private static class Filler {
    private final FillsItself owner;
    private final Object fill;

    Filler(FillsItself owner, Object fill) {
      this.owner = owner;
      this.fill = fill;
    }

    @Override
    public int hashCode() {
      owner.part = fill;
      return 7;
    }

    @Override
    public boolean equals(Object other) {
      owner.part = fill;
      ((Filler) other).owner.part = ((Filler) other).fill;
      return true;
    }
  }

  private static class FillsALaterKey {
    @BusinessKey
    private final NameFiller filler;
    @BusinessKey
    private Object name;

    FillsALaterKey(Object fill) {
      filler = new NameFiller(this, fill);
    }
  }

  /**
   * Fills in its owner's name when its hashCode runs, and both owners' when its equals runs.
   */
  private static class NameFiller {
    private final FillsALaterKey owner;
    private final Object fill;

    NameFiller(FillsALaterKey owner, Object fill) {
      this.owner = owner;
      this.fill = fill;
    }

    @Override
    public int hashCode() {
      owner.name = fill;
      return 7;
    }

    @Override
    public boolean equals(Object other) {
      owner.name = fill;
      ((NameFiller) other).owner.name = ((NameFiller) other).fill;
      return true;
    }
  }

}
