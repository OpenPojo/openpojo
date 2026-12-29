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

package com.openpojo.business;

import java.math.BigDecimal;
import java.util.Arrays;

import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

/**
 * An object that is reached a second time while it is being printed: the first time it is printed in full, after
 * that as its name and hash alone.
 */
public class BusinessIdentityToStringLoopTest {

  @Test
  public void aConstantOfTheClassItselfIsPrintedByNameAndHashOnly() {
    final Money one = new Money(BigDecimal.ONE);

    Assert.assertEquals(
        open(one) + "ZERO=" + met(Money.ZERO) + ", amount=1]",
        print(one));
  }

  @Test
  public void theConstantItselfMeetsItselfInItsOwnField() {
    Assert.assertEquals(open(Money.ZERO) + "ZERO=" + met(Money.ZERO) + ", amount=0]", print(Money.ZERO));
  }

  @Test
  public void pojoClassToStringStopsTheSameWay() {
    final Money one = new Money(BigDecimal.ONE);
    String printed = null;
    try {
      printed = PojoClassFactory.getPojoClass(Money.class).toString(one);
    } catch (StackOverflowError overflow) {
      Assert.fail("PojoClass.toString(Object) overflowed the stack on a constant of the class's own type");
    }

    Assert.assertEquals(
        open(one) + "ZERO=" + met(Money.ZERO) + ", amount=1]",
        printed);
  }

  @Test
  public void aHundredConstantsDoNotEachPrintAllTheConstants() {
    final String printed = print(new Code());

    Assert.assertTrue(printed.contains("C00=" + met(Code.C00)));
    Assert.assertTrue(printed.contains("C99=" + met(Code.C99)));
    Assert.assertTrue("Length with 100 constants: " + printed.length(), printed.length() < 10000);
  }

  @Test
  public void aStaticReferenceDoesNotShortenTheFirstInstanceFieldThatHoldsTheSameValue() {
    final Node leaf = (Node) Node.LEAF;
    final Node parent = new Node(leaf);
    final String statics = "LEAF=" + met(leaf) + ", EMPTY=null, LABEL=node, ";

    Assert.assertEquals(open(parent) + statics + "child=" + open(leaf) + statics + "child=null]]", print(parent));
  }

  @Test
  public void twoObjectsThatHoldEachOtherArePrintedInFullOnceEach() {
    final Order order = new Order(1);
    final Line line = new Line(order, 7);
    order.line = line;

    Assert.assertEquals(
        open(order) + "id=1, line=" + open(line) + "order=" + met(order) + ", number=7]]",
        print(order));
    Assert.assertEquals(
        open(line) + "order=" + open(order) + "id=1, line=" + met(line) + "], number=7]",
        print(line));
  }

  @Test
  public void aLoopThroughAListOrAnArrayEndsAtTheObjectAlreadyPrinted() {
    final Parent withList = new Parent();
    final Child first = new Child(withList, 1);
    final Child second = new Child(withList, 2);
    withList.children = Arrays.asList(first, second);

    Assert.assertEquals(
        open(withList) + "children=[" + open(first) + "parent=" + met(withList) + ", number=1], "
            + open(second) + "parent=" + met(withList) + ", number=2]]]",
        print(withList));

    final Parent withArray = new Parent();
    final Child only = new Child(withArray, 3);
    withArray.children = new Child[] { only };

    Assert.assertEquals(
        open(withArray) + "children=[" + open(only) + "parent=" + met(withArray) + ", number=3]]]",
        print(withArray));
  }

  @Test
  public void anObjectHeldByTwoFieldsIsPrintedInFullTheFirstTimeOnly() {
    final Line shared = new Line(null, 3);
    final Pair pair = new Pair(shared, shared);

    Assert.assertEquals(
        open(pair) + "first=" + open(shared) + "order=null, number=3], second=" + met(shared) + "]",
        print(pair));
  }

  @Test
  public void twoObjectsOfOneClassAreEachPrintedInFull() {
    final Line first = new Line(null, 1);
    final Line second = new Line(null, 2);
    final Pair pair = new Pair(first, second);

    Assert.assertEquals(
        open(pair) + "first=" + open(first) + "order=null, number=1], second="
            + open(second) + "order=null, number=2]]",
        print(pair));
  }

  @Test
  public void anObjectPrintedThroughTwoPojoClassesIsPrintedInFullByTheFirstInsideAnotherPrint() {
    final Derived derived = new Derived();
    final String hash = Integer.toHexString(System.identityHashCode(derived));
    final String base = Base.class.getName() + " [@" + hash + ": inherited=1]";
    final Pair pair = new Pair(derived, null);

    Assert.assertEquals(base + " " + Derived.class.getName() + " [@" + hash + ": declared=2]", print(derived));
    Assert.assertEquals(
        open(pair) + "first=" + base + " " + Derived.class.getName() + " [@" + hash + ": ...], second=null]",
        print(pair));
  }

  @Test
  public void anotherThreadStartsWithNothingPrintedAndLeavesThisThreadsAlone() {
    final Line shared = new Line(null, 3);
    final Pair inner = new Pair(new PrintsOnAnotherThread(shared), shared);
    final Pair outer = new Pair(shared, inner);
    final String inFull = open(shared) + "order=null, number=3]";

    Assert.assertEquals(
        open(outer) + "first=" + inFull + ", second="
            + open(inner) + "first=" + inFull + ", second=" + met(shared) + "]]",
        print(outer));
  }

  @Test
  public void everyCallStartsWithNothingPrinted() {
    final Money one = new Money(BigDecimal.ONE);
    final String first = print(one);

    Assert.assertEquals(first, print(one));
    Assert.assertEquals(open(Money.ZERO) + "ZERO=" + met(Money.ZERO) + ", amount=0]", print(Money.ZERO));
  }

  @Test
  public void aCallThatFailsLeavesNothingPrinted() {
    final Pair pair = new Pair(new Failing(), null);

    for (int call = 1; call <= 2; call++) {
      try {
        final String printed = pair.toString();
        Assert.fail("Call " + call + " should have thrown what the field's toString throws, it gave [" + printed + "]");
      } catch (IllegalStateException expected) {
        Assert.assertEquals("this toString fails", expected.getMessage());
      }
    }
  }

  private static String print(final Object object) {
    try {
      return object.toString();
    } catch (StackOverflowError overflow) {
      Assert.fail("toString of " + object.getClass().getName() + " overflowed the stack");
      return null;
    }
  }

  private static String open(final Object object) {
    return object.getClass().getName() + " [@" + Integer.toHexString(System.identityHashCode(object)) + ": ";
  }

  private static String met(final Object object) {
    return open(object) + "...]";
  }

  @SuppressWarnings("unused")
  private static final class Money {
    private static final Money ZERO = new Money(BigDecimal.ZERO);

    private final BigDecimal amount;

    private Money(final BigDecimal amount) {
      this.amount = amount;
    }

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static final class Code {
    private static final Code
        C00 = new Code(), C01 = new Code(), C02 = new Code(), C03 = new Code(), C04 = new Code(),
        C05 = new Code(), C06 = new Code(), C07 = new Code(), C08 = new Code(), C09 = new Code(),
        C10 = new Code(), C11 = new Code(), C12 = new Code(), C13 = new Code(), C14 = new Code(),
        C15 = new Code(), C16 = new Code(), C17 = new Code(), C18 = new Code(), C19 = new Code(),
        C20 = new Code(), C21 = new Code(), C22 = new Code(), C23 = new Code(), C24 = new Code(),
        C25 = new Code(), C26 = new Code(), C27 = new Code(), C28 = new Code(), C29 = new Code(),
        C30 = new Code(), C31 = new Code(), C32 = new Code(), C33 = new Code(), C34 = new Code(),
        C35 = new Code(), C36 = new Code(), C37 = new Code(), C38 = new Code(), C39 = new Code(),
        C40 = new Code(), C41 = new Code(), C42 = new Code(), C43 = new Code(), C44 = new Code(),
        C45 = new Code(), C46 = new Code(), C47 = new Code(), C48 = new Code(), C49 = new Code(),
        C50 = new Code(), C51 = new Code(), C52 = new Code(), C53 = new Code(), C54 = new Code(),
        C55 = new Code(), C56 = new Code(), C57 = new Code(), C58 = new Code(), C59 = new Code(),
        C60 = new Code(), C61 = new Code(), C62 = new Code(), C63 = new Code(), C64 = new Code(),
        C65 = new Code(), C66 = new Code(), C67 = new Code(), C68 = new Code(), C69 = new Code(),
        C70 = new Code(), C71 = new Code(), C72 = new Code(), C73 = new Code(), C74 = new Code(),
        C75 = new Code(), C76 = new Code(), C77 = new Code(), C78 = new Code(), C79 = new Code(),
        C80 = new Code(), C81 = new Code(), C82 = new Code(), C83 = new Code(), C84 = new Code(),
        C85 = new Code(), C86 = new Code(), C87 = new Code(), C88 = new Code(), C89 = new Code(),
        C90 = new Code(), C91 = new Code(), C92 = new Code(), C93 = new Code(), C94 = new Code(),
        C95 = new Code(), C96 = new Code(), C97 = new Code(), C98 = new Code(), C99 = new Code();

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static final class Node {
    private static final Object LEAF = new Node(null);
    private static final Node EMPTY = null;
    private static final String LABEL = "node";

    private final Node child;

    private Node(final Node child) {
      this.child = child;
    }

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static final class Order {
    private final int id;
    private Line line;

    private Order(final int id) {
      this.id = id;
    }

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static final class Line {
    private final Order order;
    private final int number;

    private Line(final Order order, final int number) {
      this.order = order;
      this.number = number;
    }

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static final class Pair {
    private final Object first;
    private final Object second;

    private Pair(final Object first, final Object second) {
      this.first = first;
      this.second = second;
    }

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static final class Parent {
    private Object children;

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static final class Child {
    private final Parent parent;
    private final int number;

    private Child(final Parent parent, final int number) {
      this.parent = parent;
      this.number = number;
    }

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }

  @SuppressWarnings("unused")
  private static class Base {
    private final int inherited = 1;
  }

  @SuppressWarnings("unused")
  private static final class Derived extends Base {
    private final int declared = 2;

    @Override
    public String toString() {
      return PojoClassFactory.getPojoClass(Base.class).toString(this) + " "
          + PojoClassFactory.getPojoClass(Derived.class).toString(this);
    }
  }

  private static final class PrintsOnAnotherThread {
    private final Object object;

    private PrintsOnAnotherThread(final Object object) {
      this.object = object;
    }

    @Override
    public String toString() {
      final String[] printed = new String[1];
      final Throwable[] failure = new Throwable[1];
      final Thread thread = new Thread(new Runnable() {
        @Override
        public void run() {
          try {
            printed[0] = object.toString();
          } catch (Throwable thrown) {
            failure[0] = thrown;
          }
        }
      });
      thread.start();
      try {
        thread.join();
      } catch (InterruptedException interrupted) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException("Interrupted while the other thread printed", interrupted);
      }
      if (failure[0] != null)
        throw new IllegalStateException("The other thread failed to print", failure[0]);
      return printed[0];
    }
  }

  private static final class Failing {
    @Override
    public String toString() {
      throw new IllegalStateException("this toString fails");
    }
  }
}
