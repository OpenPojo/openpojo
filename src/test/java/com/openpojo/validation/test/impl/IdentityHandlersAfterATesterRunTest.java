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

package com.openpojo.validation.test.impl;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import com.openpojo.business.identity.IdentityFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoDispatchingHashCodeAndEquals;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoNotDispatchingEquals;
import com.openpojo.validation.test.impl.sampleclasses.ABusinessPojoNotDispatchingHashCode;
import com.openpojo.validation.test.impl.sampleclasses.Bad_AGetterAndSetterClass;
import com.openpojo.validation.test.impl.sampleclasses.Good_AGetterAndSetterClass;
import com.openpojo.validation.test.impl.sampleclasses.SharedValues_AGetterAndSetterClass;
import com.openpojo.validation.test.impl.sampleclasses.ToStringTester_DispatchingToBusinessIdentity;
import com.openpojo.validation.test.impl.sampleclasses.ToStringTester_NotDispatchingToBusinessIdentity;
import org.junit.Assert;
import org.junit.Test;

/**
 * A tester registers an identity handler for the instance or the value it tests. Every BusinessIdentity call walks the
 * registered handlers, so one a tester leaves behind slows every later equals, hashCode and toString in the JVM, and
 * keeps the class it was registered for from being unloaded (#311).
 */
public class IdentityHandlersAfterATesterRunTest {
  private static final int THREADS = 8;
  private static final int RUNS_ON_EACH_THREAD = 500;

  @Test
  public void toStringTesterLeavesNoHandlerWhenTheClassPasses() throws Exception {
    assertNoHandlerIsLeftByAPassingRun(new ToStringTester(), ToStringTester_DispatchingToBusinessIdentity.class);
  }

  @Test
  public void toStringTesterLeavesNoHandlerWhenTheClassFails() throws Exception {
    assertNoHandlerIsLeftByAFailingRun(new ToStringTester(), ToStringTester_NotDispatchingToBusinessIdentity.class,
        "Expected string mismatch");
  }

  @Test
  public void businessIdentityTesterLeavesNoHandlerWhenTheClassPasses() throws Exception {
    assertNoHandlerIsLeftByAPassingRun(new BusinessIdentityTester(), ABusinessPojoDispatchingHashCodeAndEquals.class);
  }

  /**
   * The two samples are named the wrong way round: the one called NotDispatchingHashCode has an equals of its own, and
   * the one called NotDispatchingEquals a hashCode of its own.
   */
  @Test
  public void businessIdentityTesterLeavesNoHandlerWhenEqualsFails() throws Exception {
    assertNoHandlerIsLeftByAFailingRun(new BusinessIdentityTester(), ABusinessPojoNotDispatchingHashCode.class,
        "not dispatching 'equals()' calls");
  }

  @Test
  public void businessIdentityTesterLeavesNoHandlerWhenHashCodeFails() throws Exception {
    assertNoHandlerIsLeftByAFailingRun(new BusinessIdentityTester(), ABusinessPojoNotDispatchingEquals.class,
        "not dispatching 'hashCode()' calls");
  }

  @Test
  public void getterTesterLeavesNoHandlerWhenTheClassPasses() throws Exception {
    assertNoHandlerIsLeftByAPassingRun(new GetterTester(), Good_AGetterAndSetterClass.class);
  }

  @Test
  public void getterTesterLeavesNoHandlerWhenTheClassFails() throws Exception {
    assertNoHandlerIsLeftByAFailingRun(new GetterTester(), Bad_AGetterAndSetterClass.class,
        "Getter returned non equal value");
  }

  @Test
  public void setterTesterLeavesNoHandlerWhenTheClassPasses() throws Exception {
    assertNoHandlerIsLeftByAPassingRun(new SetterTester(), Good_AGetterAndSetterClass.class);
  }

  @Test
  public void setterTesterLeavesNoHandlerWhenTheClassFails() throws Exception {
    assertNoHandlerIsLeftByAFailingRun(new SetterTester(), Bad_AGetterAndSetterClass.class,
        "Setter test failed");
  }

  /**
   * Threads that test the same class get the same instances as values, a Boolean or an enum constant, so each must
   * remove the handler it registered and not another thread's for the same value. Nothing here makes two threads
   * meet on a value, so this can pass by luck where SameInstanceIdentityHandlerStubTest, which needs no threads,
   * cannot.
   */
  @Test
  public void getterAndSetterTestersLeaveNoHandlerOnSeveralThreads() throws Exception {
    final PojoClass pojoClass = PojoClassFactory.getPojoClass(SharedValues_AGetterAndSetterClass.class);
    final List<Throwable> thrown = Collections.synchronizedList(new ArrayList<Throwable>());
    final CountDownLatch start = new CountDownLatch(1);
    final int before = registeredHandlers();

    final Thread[] threads = new Thread[THREADS];
    for (int i = 0; i < THREADS; i++) {
      threads[i] = new Thread(() -> {
        try {
          start.await();
          for (int run = 0; run < RUNS_ON_EACH_THREAD; run++) {
            new GetterTester().run(pojoClass);
            new SetterTester().run(pojoClass);
          }
        } catch (Throwable failure) {
          thrown.add(failure);
        }
      });
      threads[i].start();
    }
    start.countDown();
    for (Thread thread : threads)
      thread.join();

    if (!thrown.isEmpty())
      throw new AssertionError("Thrown by the testers on " + thrown.size() + " of " + THREADS + " threads, the first"
          + " is the cause", thrown.get(0));
    Assert.assertEquals("Identity handlers registered after the runs", before, registeredHandlers());
  }

  private static void assertNoHandlerIsLeftByAPassingRun(Tester tester, Class<?> passes) throws Exception {
    final int before = registeredHandlers();
    tester.run(PojoClassFactory.getPojoClass(passes));
    Assert.assertEquals("Identity handlers registered after " + tester.getClass().getSimpleName() + " passed "
        + passes.getSimpleName(), before, registeredHandlers());
  }

  private static void assertNoHandlerIsLeftByAFailingRun(Tester tester, Class<?> fails, String failure)
      throws Exception {
    final int before = registeredHandlers();
    try {
      tester.run(PojoClassFactory.getPojoClass(fails));
    } catch (AssertionError expected) {
      Assert.assertTrue(expected.getMessage(), expected.getMessage().contains(failure));
      Assert.assertEquals("Identity handlers registered after " + tester.getClass().getSimpleName() + " failed "
          + fails.getSimpleName(), before, registeredHandlers());
      return;
    }
    Assert.fail(tester.getClass().getSimpleName() + " should have failed " + fails.getSimpleName());
  }

  /**
   * IdentityFactory has no way to ask for its handlers, so the list is read as it is kept.
   */
  private static int registeredHandlers() throws Exception {
    final Field handlers = IdentityFactory.class.getDeclaredField("identityHandlers");
    handlers.setAccessible(true);
    return ((List<?>) handlers.get(null)).size();
  }
}
