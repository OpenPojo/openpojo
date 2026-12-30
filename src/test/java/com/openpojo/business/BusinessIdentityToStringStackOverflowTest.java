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

package com.openpojo.business;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.internal.utils.ToStringHelper;
import com.openpojo.utils.isolated.IsolatedOpenPojo;
import org.junit.Assert;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A thread whose stack overflowed inside {@code BusinessIdentity.toString} prints as it did before: nothing of the
 * call that failed stays on the thread (#424).
 * <br>
 * What this guards against was a call in the {@code finally} that empties the thread's set of printed objects: with
 * the stack nearly full the call was refused and the set stayed. It happened only in a {@code toString} the JIT
 * compiler had optimised without ever having seen it fail, so the first test, which overflows the stack, cannot
 * fail every time for such a call. The second reads the class file and fails for any call there.
 */
public class BusinessIdentityToStringStackOverflowTest {
  private static final long STACK_SIZE = 128 * 1024;
  private static final long JOIN_MILLIS = 60000;
  private static final String HELPER = ToStringHelper.class.getName().replace('.', '/') + ".class";
  private static final String PRINTING_METHOD = "pojoClassToString";

  /**
   * Other tests make {@code toString} fail, so OpenPojo runs here in a class loader of its own, where its code starts
   * as it does in a new JVM, and prints many times before the first overflow. Those first prints, which load and
   * initialise that OpenPojo, run on this thread; only the overflows run on the thread with the small stack.
   */
  @Test
  public void aThreadPrintsAsBeforeAfterItsStackOverflowedInsideToString() throws Exception {
    final Throwable thrown = IsolatedOpenPojo.with(BusinessIdentityToStringStackOverflowTest.class, new URL[0],
        new IsolatedOpenPojo.Run<Throwable>() {
          @Override
          public Throwable in(final ClassLoader openPojo) throws Exception {
            return overflowTheStackIn(openPojo);
          }
        });

    if (thrown instanceof AssertionError)
      throw (AssertionError) thrown;
    if (thrown != null)
      throw new AssertionError("Overflowing the stack inside toString ended with " + thrown, thrown);
  }

  /**
   * @return what the thread with the small stack threw, or null.
   */
  private static Throwable overflowTheStackIn(final ClassLoader openPojo) throws Exception {
    final Class<?> overflows = openPojo.loadClass(Overflows.class.getName());
    overflows.getMethod("printManyTimes").invoke(null);
    final Method overflow = overflows.getMethod("insideToString");
    final Throwable[] thrown = new Throwable[1];
    final Thread thread = new Thread(null, new Runnable() {
      @Override
      public void run() {
        try {
          overflow.invoke(null);
        } catch (InvocationTargetException invoked) {
          thrown[0] = invoked.getCause();
        } catch (Throwable unexpected) {
          thrown[0] = unexpected;
        }
      }
    }, "overflows-inside-toString", STACK_SIZE);
    thread.start();
    thread.join(JOIN_MILLIS);
    Assert.assertFalse("The thread was still overflowing its stack after " + JOIN_MILLIS / 1000 + " seconds",
        thread.isAlive());
    return thrown[0];
  }

  /**
   * javac puts both copies of a {@code finally}, the one before the return and the one that rethrows, after the end
   * of the {@code try} block: no instruction from there to the end of the method may be a call.
   */
  @Test
  public void emptyingTheSetOfPrintedObjectsNeedsNoCall() throws IOException {
    final List<String> calls = new ArrayList<String>();
    final int[] methodsRead = new int[1];
    final InputStream classFile = ToStringHelper.class.getClassLoader().getResourceAsStream(HELPER);
    Assert.assertNotNull("The class file was not found: " + HELPER, classFile);
    try {
      new ClassReader(classFile).accept(new ClassVisitor(Opcodes.ASM9) {
        @Override
        public MethodVisitor visitMethod(final int access, final String name, final String descriptor,
                                         final String signature, final String[] exceptions) {
          if (!name.equals(PRINTING_METHOD))
            return null;
          methodsRead[0]++;
          return new CallsAfterTheTryBlock(calls);
        }
      }, 0);
    } finally {
      classFile.close();
    }

    Assert.assertEquals("Methods named " + PRINTING_METHOD + " in " + HELPER, 1, methodsRead[0]);
    Assert.assertEquals("Calls after the try block of " + PRINTING_METHOD + ", where a call can be refused when the"
        + " stack is nearly full", Collections.emptyList(), calls);
  }

  /**
   * Collects the calls a method makes after the end of its first {@code try} block.
   */
  private static final class CallsAfterTheTryBlock extends MethodVisitor {
    private final List<String> calls;
    private Label endOfTry;
    private boolean afterTry;

    private CallsAfterTheTryBlock(final List<String> calls) {
      super(Opcodes.ASM9);
      this.calls = calls;
      calls.add("no try block was found");
    }

    @Override
    public void visitTryCatchBlock(final Label start, final Label end, final Label handler, final String type) {
      if (endOfTry == null) {
        endOfTry = end;
        calls.clear();
      }
    }

    @Override
    public void visitLabel(final Label label) {
      if (label == endOfTry)
        afterTry = true;
    }

    @Override
    public void visitMethodInsn(final int opcode, final String owner, final String name, final String descriptor,
                                final boolean isInterface) {
      if (afterTry)
        calls.add(owner + "." + name);
    }

    @Override
    public void visitInvokeDynamicInsn(final String name, final String descriptor, final Handle bootstrapMethod,
                                       final Object... bootstrapMethodArguments) {
      if (afterTry)
        calls.add("invokedynamic " + name);
    }
  }

  /**
   * What the test has the loader's own copy of OpenPojo do.
   */
  public static final class Overflows {
    private static final int WARM_UP_CALLS = 100000;
    private static final int ROUNDS = 60;
    private static final int DEPTHS_BEFORE_THE_LAST = 40;
    private static final Order ORDER = new Order();

    private static int deepest;

    private Overflows() {
    }

    /**
     * The prints before the first overflow, enough of them for the JIT compiler to optimise {@code toString}.
     */
    public static void printManyTimes() {
      for (int call = 0; call < WARM_UP_CALLS; call++)
        printAtDepth(ORDER, 0, call % 8);
    }

    /**
     * Prints an object at each of the last depths before the stack ends, so the stack runs out one frame further
     * into {@code toString} each time, and after each prints it twice from the top. For a thread with a small stack.
     *
     * @throws AssertionError
     *     when the object prints differently after an overflow, or the stack never overflowed.
     */
    public static void insideToString() {
      final String before = ORDER.toString();
      int overflows = 0;
      for (int round = 0; round < ROUNDS; round++) {
        final int lastDepth = depthTheStackAllows();
        for (int depth = Math.max(0, lastDepth - DEPTHS_BEFORE_THE_LAST); depth <= lastDepth; depth++) {
          if (overflows(ORDER, depth))
            overflows++;
          for (int print = 1; print <= 2; print++) {
            final String after = ORDER.toString();
            if (!before.equals(after))
              throw new AssertionError("After " + overflows + " stack overflows the thread printed [" + after
                  + "], before them [" + before + "]");
          }
        }
      }
      if (overflows == 0)
        throw new AssertionError("The stack never overflowed");
    }

    private static int depthTheStackAllows() {
      try {
        printAtDepth(null, 0, Integer.MAX_VALUE);
      } catch (StackOverflowError expected) {
        return deepest;
      }
      throw new IllegalStateException("A recursion without end did not overflow the stack");
    }

    private static boolean overflows(final Object object, final int depth) {
      try {
        printAtDepth(object, 0, depth);
        return false;
      } catch (StackOverflowError overflow) {
        return true;
      } catch (InternalError wrapped) {
        // since JDK 18 Field.get wraps what its method handle throws, a StackOverflowError included
        if (wrapped.getCause() instanceof StackOverflowError)
          return true;
        throw wrapped;
      }
    }

    private static String printAtDepth(final Object object, final int depth, final int bottom) {
      deepest = depth;
      return depth == bottom ? object.toString() : printAtDepth(object, depth + 1, bottom);
    }
  }

  @SuppressWarnings("unused")
  private static final class Order {
    private final int id = 1;

    @Override
    public String toString() {
      return BusinessIdentity.toString(this);
    }
  }
}
