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

import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.exception.BusinessException;
import com.openpojo.business.internal.utils.BusinessPojoHelper;
import com.openpojo.business.sampleclasses.SelfReferring;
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
   * The one pass validates only when it must, which can first happen at the bottom of an overflowed stack (#288). A
   * class whose initialization fails there stays unusable, so this runs in OpenPojos that have validated nothing yet,
   * each overflowing at another point of a call.
   */
  @Test
  public void anOverflowInAFreshOpenPojoLeavesValidationWorking() throws Exception {
    for (int pages = 8; pages < 40; pages++)
      overflowInAFreshOpenPojo(pages * 16384L);
  }

  private static void overflowInAFreshOpenPojo(long stackSize) throws Exception {
    ClassLoader loader = new URLClassLoader(new URL[] {
        BusinessPojoHelper.class.getProtectionDomain().getCodeSource().getLocation(),
        SelfReferring.class.getProtectionDomain().getCodeSource().getLocation() },
        ClassLoader.getSystemClassLoader().getParent());
    Class<?> selfReferring = loader.loadClass(SelfReferring.class.getName());
    final Object valid = selfReferring.getConstructor(String.class).newInstance("name");
    final Object invalid = selfReferring.getConstructor(String.class).newInstance((Object) null);
    Class<?> businessIdentity = loader.loadClass(BusinessIdentity.class.getName());
    final Method getHashCode = businessIdentity.getMethod("getHashCode", Object.class);
    final Method areEqual = businessIdentity.getMethod("areEqual", Object.class, Object.class);

    final Throwable[] thrown = new Throwable[4];
    Thread calls = new Thread(null, new Runnable() {
      public void run() {
        thrown[0] = thrownBy(getHashCode, valid);
        thrown[1] = thrownBy(areEqual, valid, selfReferring(valid));
        thrown[2] = thrownBy(getHashCode, invalid);
        thrown[3] = thrownBy(areEqual, valid, invalid);
      }

      private Object selfReferring(Object like) {
        try {
          return like.getClass().getConstructor(String.class).newInstance("name");
        } catch (Exception e) {
          throw new IllegalStateException(e);
        }
      }
    }, "overflow", stackSize);
    calls.start();
    calls.join(60000);
    Assert.assertFalse("The calls were still running after 60 seconds", calls.isAlive());

    String stack = "With a stack of " + stackSize + " bytes: ";
    Assert.assertEquals(stack + thrown[0], StackOverflowError.class.getName(), thrown[0].getClass().getName());
    Assert.assertEquals(stack + thrown[1], StackOverflowError.class.getName(), thrown[1].getClass().getName());
    Assert.assertEquals(stack + thrown[2], BusinessException.class.getName(), thrown[2].getClass().getName());
    Assert.assertEquals(stack + thrown[3], BusinessException.class.getName(), thrown[3].getClass().getName());
  }

  private static Throwable thrownBy(Method method, Object... arguments) {
    try {
      method.invoke(null, arguments);
    } catch (InvocationTargetException expected) {
      return expected.getCause();
    } catch (IllegalAccessException e) {
      return e;
    }
    return null;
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
    final ClassLoader loader = new URLClassLoader(
        new URL[] { BusinessPojoHelper.class.getProtectionDomain().getCodeSource().getLocation() },
        ClassLoader.getSystemClassLoader().getParent());
    final Method getBusinessKeyFields =
        loader.loadClass(BusinessPojoHelper.class.getName()).getMethod("getBusinessKeyFields", Class.class);
    final Class<?> businessIdentity = loader.loadClass(BusinessIdentity.class.getName());
    final Method getHashCode = businessIdentity.getMethod("getHashCode", Object.class);
    final Method areEqual = businessIdentity.getMethod("areEqual", Object.class, Object.class);
    final Throwable[] failure = new Throwable[1];
    Thread lookUp = new Thread(new Runnable() {
      public void run() {
        try {
          for (Object jdkObject : new Object[] { new Object(), "text", new java.util.ArrayList<Object>() }) {
            Assert.assertTrue(((List<?>) getBusinessKeyFields.invoke(null, jdkObject.getClass())).isEmpty());
            assertRefusedForHavingNoKeys(getHashCode, jdkObject);
            assertRefusedForHavingNoKeys(areEqual, jdkObject, jdkObject);
          }
        } catch (Throwable thrown) {
          failure[0] = thrown;
        }
      }
    });
    lookUp.setContextClassLoader(loader);
    lookUp.start();
    lookUp.join(30000);
    Assert.assertFalse("The other OpenPojo was still looking up JDK classes after 30 seconds", lookUp.isAlive());
    if (failure[0] != null)
      throw new AssertionError(failure[0]);
    return new WeakReference<ClassLoader>(loader);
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
