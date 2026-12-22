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

import java.lang.management.ManagementFactory;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.exception.BusinessException;
import com.openpojo.business.internal.utils.BusinessPojoHelper;
import com.openpojo.business.internal.utils.OnePassIdentity;
import com.openpojo.business.sampleclasses.SelfReferring;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * The business keys of a class belong to the class, not its name: a class of the same name from another class loader
 * has its own, and looking them up keeps no class loader alive (#270).
 */
public class BusinessIdentityClassLoaderTest {
  private static final int GC_ATTEMPTS = 50;
  private static final long DEFAULT_STACK = 0;

  public static class RequiredKey {
    @BusinessKey
    private Character key;

    public Character getKey() {
      return key;
    }

    public void setKey(Character key) {
      this.key = key;
    }
  }

  public static class CompositeKey {
    @BusinessKey(composite = true)
    private Character key;

    public Character getKey() {
      return key;
    }

    public void setKey(Character key) {
      this.key = key;
    }
  }

  public static class KeyedParent {
    @BusinessKey
    public String id = "same";
  }

  @Test
  public void theSameClassFromTwoLoadersHasAHashCodeInEach() throws Exception {
    Class<?> first = classWithKeys("SameHashCode", "name");
    Class<?> second = classWithKeys("SameHashCode", "name");
    Assert.assertNotSame(first, second);

    int hashCode = BusinessIdentity.getHashCode(instanceOf(first, "name", "a"));
    Assert.assertEquals(hashCode, BusinessIdentity.getHashCode(instanceOf(second, "name", "a")));
  }

  @Test
  public void theSameClassFromTwoLoadersIsComparedInEach() throws Exception {
    for (int loader = 0; loader < 2; loader++) {
      Class<?> type = classWithKeys("SameEquality", "name");
      Assert.assertTrue(BusinessIdentity.areEqual(instanceOf(type, "name", "a"), instanceOf(type, "name", "a")));
      Assert.assertFalse(BusinessIdentity.areEqual(instanceOf(type, "name", "a"), instanceOf(type, "name", "b")));
    }
  }

  @Test
  public void aKeyOnlyTheSecondLoadersClassDeclaresIsCompared() throws Exception {
    Class<?> first = classWithKeys("AddedKey");
    Class<?> second = classWithKeys("AddedKey", "region");

    Assert.assertTrue(BusinessIdentity.areEqual(first.newInstance(), first.newInstance()));
    Assert.assertFalse("The objects differ in the key region",
        BusinessIdentity.areEqual(instanceOf(second, "region", "east"), instanceOf(second, "region", "west")));
  }

  @Test
  public void usingBusinessIdentityDoesNotKeepAClassLoaderAlive() throws Exception {
    assertCollected("The class loader", loaderOfAClassWhoseHashCodeWasGenerated());
  }

  @Test
  public void lookingUpJdkClassesDoesNotKeepOpenPojosOwnLoaderAlive() throws Exception {
    assertCollected("OpenPojo's class loader", loaderOfAnotherOpenPojoThatLookedUpJdkClasses());
  }

  /**
   * Its first validation can run at the bottom of an overflowed stack, so the one pass loads what validation needs
   * before any call (#288).
   */
  @Test
  public void aFreshOpenPojoLoadsWhatValidationNeedsBeforeTheFirstCall() throws Exception {
    final FreshOpenPojo openPojo = new FreshOpenPojo();
    runIn(openPojo, DEFAULT_STACK, new Task() {
      public void run() throws Exception {
        Class.forName(OnePassIdentity.class.getName(), true, openPojo);
      }
    });

    for (String needed : new String[] { "com.openpojo.business.identity.impl.DefaultBusinessValidator",
        PojoClassFactory.class.getName() })
      Assert.assertTrue(needed + " was not loaded", openPojo.requested.contains(needed));
  }

  /**
   * Once a class's keys are known, reporting what is missing from one of its objects loads no class, OpenPojo's or
   * the JDK's, so it cannot fail for lack of stack either (#288).
   */
  @Test
  public void aFreshOpenPojoReportsAMissingKeyWithoutLoadingAClass() throws Exception {
    final FreshOpenPojo openPojo = new FreshOpenPojo();
    final List<String> loadedWhileReporting = new ArrayList<String>();
    runIn(openPojo, DEFAULT_STACK, new Task() {
      public void run() throws Exception {
        Method getHashCode =
            openPojo.loadClass(BusinessIdentity.class.getName()).getMethod("getHashCode", Object.class);
        String refused = BusinessException.class.getName();
        Assert.assertEquals(refused, thrownBy(getHashCode, new Object()));
        for (Class<?> sample : new Class<?>[] { RequiredKey.class, CompositeKey.class }) {
          Class<?> type = openPojo.loadClass(sample.getName());
          Object valid = type.newInstance();
          type.getMethod("setKey", Character.class).invoke(valid, 'k');
          getHashCode.invoke(null, valid);
          Object invalid = type.newInstance();

          openPojo.requested.clear();
          long before = loadedClasses();
          String thrown = thrownBy(getHashCode, invalid);
          long loaded = loadedClasses() - before;
          loadedWhileReporting.addAll(openPojo.requested);
          if (loaded != 0)
            loadedWhileReporting.add(loaded + " classes loaded for " + sample.getSimpleName());
          Assert.assertEquals(refused, thrown);
        }
      }
    });
    Assert.assertEquals(Collections.emptyList(), loadedWhileReporting);
  }

  /**
   * The one pass validates only when it must, which can first happen at the bottom of an overflowed stack (#288). A
   * class whose initialization fails there stays unusable, so this runs in OpenPojos that have validated nothing yet,
   * each overflowing at another point of a call where the platform honours a thread's stack size.
   */
  @Test
  public void anOverflowInAFreshOpenPojoLeavesValidationWorking() throws Exception {
    for (int pages = 64; pages < 96; pages++)
      overflowInAFreshOpenPojo(pages * 16384L);
  }

  private static void overflowInAFreshOpenPojo(long stackSize) throws Exception {
    final FreshOpenPojo openPojo = new FreshOpenPojo();
    final String[] thrown = new String[4];
    runIn(openPojo, stackSize, new Task() {
      public void run() throws Exception {
        Class<?> selfReferring = openPojo.loadClass(SelfReferring.class.getName());
        Object valid = selfReferring.getConstructor(String.class).newInstance("name");
        Object other = selfReferring.getConstructor(String.class).newInstance("name");
        Object invalid = selfReferring.getConstructor(String.class).newInstance((Object) null);
        Class<?> businessIdentity = openPojo.loadClass(BusinessIdentity.class.getName());
        Method getHashCode = businessIdentity.getMethod("getHashCode", Object.class);
        Method areEqual = businessIdentity.getMethod("areEqual", Object.class, Object.class);

        thrown[0] = thrownBy(getHashCode, valid);
        thrown[1] = thrownBy(areEqual, valid, other);
        thrown[2] = thrownBy(getHashCode, invalid);
        thrown[3] = thrownBy(areEqual, valid, invalid);
      }
    });

    String stack = "With a stack of " + stackSize + " bytes, ";
    Assert.assertEquals(stack + "getHashCode of a valid object", StackOverflowError.class.getName(), thrown[0]);
    Assert.assertEquals(stack + "areEqual of valid objects", StackOverflowError.class.getName(), thrown[1]);
    Assert.assertEquals(stack + "getHashCode of an invalid object", BusinessException.class.getName(), thrown[2]);
    Assert.assertEquals(stack + "areEqual with an invalid object", BusinessException.class.getName(), thrown[3]);
  }

  /**
   * The name of the class the method threw, or what went wrong.
   */
  private static String thrownBy(Method method, Object... arguments) {
    try {
      return "nothing thrown, returned " + method.invoke(null, arguments);
    } catch (InvocationTargetException expected) {
      return expected.getCause().getClass().getName();
    } catch (Throwable unexpected) {
      return "the call itself failed: " + unexpected;
    }
  }

  private static long loadedClasses() {
    return ManagementFactory.getClassLoadingMXBean().getTotalLoadedClassCount();
  }

  private static WeakReference<ClassLoader> loaderOfAClassWhoseHashCodeWasGenerated() throws Exception {
    Class<?> type = classWithKeys("ThrownAway", "name");
    BusinessIdentity.getHashCode(instanceOf(type, "name", "a"));
    return new WeakReference<ClassLoader>(type.getClassLoader());
  }

  /**
   * The other OpenPojo runs on a thread of its own, so nothing on this thread refers to it afterwards.
   */
  private static WeakReference<ClassLoader> loaderOfAnotherOpenPojoThatLookedUpJdkClasses() throws Exception {
    final URLClassLoader openPojo = new URLClassLoader(
        new URL[] { BusinessPojoHelper.class.getProtectionDomain().getCodeSource().getLocation() },
        ClassLoader.getSystemClassLoader().getParent());
    runIn(openPojo, DEFAULT_STACK, new Task() {
      public void run() throws Exception {
        Method getBusinessKeyFields =
            openPojo.loadClass(BusinessPojoHelper.class.getName()).getMethod("getBusinessKeyFields", Class.class);
        Class<?> businessIdentity = openPojo.loadClass(BusinessIdentity.class.getName());
        Method getHashCode = businessIdentity.getMethod("getHashCode", Object.class);
        Method areEqual = businessIdentity.getMethod("areEqual", Object.class, Object.class);
        for (Object jdkObject : new Object[] { new Object(), "text", new java.util.ArrayList<Object>() }) {
          Assert.assertTrue(((List<?>) getBusinessKeyFields.invoke(null, jdkObject.getClass())).isEmpty());
          assertRefusedForHavingNoKeys(getHashCode, jdkObject);
          assertRefusedForHavingNoKeys(areEqual, jdkObject, jdkObject);
        }
      }
    });
    return new WeakReference<ClassLoader>(openPojo);
  }

  /**
   * Runs the task on a thread of its own, with the given stack size and the other OpenPojo as its context class
   * loader, then closes that OpenPojo.
   */
  private static void runIn(URLClassLoader openPojo, long stackSize, final Task task) throws Exception {
    final Throwable[] failure = new Throwable[1];
    try {
      Thread thread = new Thread(null, new Runnable() {
        public void run() {
          try {
            task.run();
          } catch (Throwable thrown) {
            failure[0] = thrown;
          }
        }
      }, "other OpenPojo", stackSize);
      thread.setContextClassLoader(openPojo);
      thread.start();
      thread.join(60000);
      Assert.assertFalse("The other OpenPojo was still running after 60 seconds", thread.isAlive());
    } finally {
      openPojo.close();
    }
    if (failure[0] != null)
      throw new AssertionError(failure[0]);
  }

  private interface Task {
    void run() throws Exception;
  }

  /**
   * An OpenPojo of its own, with the sample classes, that keeps the name of every class asked of it.
   */
  private static class FreshOpenPojo extends URLClassLoader {
    private final Set<String> requested = Collections.synchronizedSet(new HashSet<String>());

    FreshOpenPojo() {
      super(new URL[] { BusinessPojoHelper.class.getProtectionDomain().getCodeSource().getLocation(),
          SelfReferring.class.getProtectionDomain().getCodeSource().getLocation() },
          ClassLoader.getSystemClassLoader().getParent());
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
      requested.add(name);
      return super.loadClass(name, resolve);
    }
  }

  private static void assertRefusedForHavingNoKeys(Method method, Object... arguments) throws Exception {
    try {
      method.invoke(null, arguments);
      Assert.fail(method.getName() + " took an object with no business keys");
    } catch (InvocationTargetException expected) {
      Assert.assertEquals(BusinessException.class.getName(), expected.getCause().getClass().getName());
    }
  }

  private static void assertCollected(String what, WeakReference<ClassLoader> loader) throws InterruptedException {
    for (int i = 0; i < GC_ATTEMPTS && loader.get() != null; i++) {
      System.gc();
      Thread.sleep(10);
    }
    Assert.assertNull(what + " is still reachable", loader.get());
  }

  private static Object instanceOf(Class<?> type, String key, String value) throws Exception {
    Object instance = type.newInstance();
    type.getField(key).set(instance, value);
    return instance;
  }

  /**
   * Generates a class that extends {@link KeyedParent}, in a class loader of its own.
   *
   * @param keys
   *     The names of the public {@code @BusinessKey String} fields it declares.
   */
  private static Class<?> classWithKeys(String name, String... keys) throws ClassNotFoundException {
    String parent = Type.getInternalName(KeyedParent.class);
    ClassWriter writer = new ClassWriter(0);
    writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, name, null, parent, null);
    for (String key : keys)
      writer.visitField(Opcodes.ACC_PUBLIC, key, Type.getDescriptor(String.class), null, null)
          .visitAnnotation(Type.getDescriptor(BusinessKey.class), true).visitEnd();
    MethodVisitor constructor = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
    constructor.visitCode();
    constructor.visitVarInsn(Opcodes.ALOAD, 0);
    constructor.visitMethodInsn(Opcodes.INVOKESPECIAL, parent, "<init>", "()V", false);
    constructor.visitInsn(Opcodes.RETURN);
    constructor.visitMaxs(1, 1);
    constructor.visitEnd();
    writer.visitEnd();

    final byte[] bytes = writer.toByteArray();
    return new ClassLoader(KeyedParent.class.getClassLoader()) {
      @Override
      protected Class<?> findClass(String className) {
        return defineClass(className, bytes, 0, bytes.length);
      }
    }.loadClass(name);
  }
}
