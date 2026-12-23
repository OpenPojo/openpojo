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

package com.openpojo.reflection.internal.cache;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Collections;

import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.coverage.service.PojoCoverageFilterService;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.cache.sample.APrefixedPojo;
import com.openpojo.reflection.internal.cache.sample.AnUnlinkablePojo;
import com.openpojo.reflection.internal.coverage.DefaultPojoCoverageFilterService;
import com.openpojo.reflection.utils.AttributeHelper;
import com.openpojo.registry.ServiceRegistrar;
import com.openpojo.registry.internal.ScopedConfiguration;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import static org.hamcrest.Matchers.containsString;

/**
 * The PojoClass cache is keyed by the class, not its name, keeps an entry while the class is reachable, lets a class
 * loader go, and is cleared when field prefixes change, for every validator's prefixes alike (#197).
 */
public class PojoClassCacheTest {
  private static final int GC_ATTEMPTS = 50;

  @Before
  @After
  public void clearPrefixesAndCache() {
    AttributeHelper.clearRegistry();
    PojoCache.clear();
  }

  @Test
  public void aClassOfTheSameNameFromAnotherLoaderGetsItsOwnPojoClass() throws Exception {
    Class<?> other = new IsolatedLoader().loadClass(APrefixedPojo.class.getName());
    Assert.assertNotSame(APrefixedPojo.class, other);

    PojoClassFactory.getPojoClass(APrefixedPojo.class);
    Assert.assertSame(other, PojoClassFactory.getPojoClass(other).getClazz());
    Assert.assertSame(APrefixedPojo.class, PojoClassFactory.getPojoClass(APrefixedPojo.class).getClazz());
  }

  @Test
  public void aClassOfTheSameNameFromAnotherLoaderGetsItsOwnPojoClassUnderAValidatorsPrefixes() throws Exception {
    Class<?> other = new IsolatedLoader().loadClass(APrefixedPojo.class.getName());
    ScopedConfiguration previous = scopedPrefix("x").enter();
    try {
      PojoClassFactory.getPojoClass(APrefixedPojo.class);
      Assert.assertSame(other, PojoClassFactory.getPojoClass(other).getClazz());
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  @Test
  public void aPojoClassIsKeptAcrossGarbageCollections() {
    PojoClass first = PojoClassFactory.getPojoClass(APrefixedPojo.class);
    collectGarbage();
    Assert.assertSame(first, PojoClassFactory.getPojoClass(APrefixedPojo.class));
  }

  @Test
  public void aPojoClassUnderAValidatorsPrefixesIsKeptAcrossGarbageCollections() {
    ScopedConfiguration previous = scopedPrefix("x").enter();
    try {
      PojoClass first = PojoClassFactory.getPojoClass(APrefixedPojo.class);
      collectGarbage();
      Assert.assertSame(first, PojoClassFactory.getPojoClass(APrefixedPojo.class));
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  @Test
  public void theCacheDoesNotKeepAClassLoaderAlive() throws Exception {
    WeakReference<ClassLoader> loader = loadAndLookUpInAThrowawayLoader();
    for (int i = 0; i < GC_ATTEMPTS && loader.get() != null; i++)
      collectGarbage();
    Assert.assertNull("The class loader is still reachable", loader.get());
  }

  @Test
  public void lookingUpJdkClassesDoesNotKeepOpenPojosOwnLoaderAlive() throws Exception {
    WeakReference<ClassLoader> openPojoLoader = lookUpJdkClassesWithAnotherCopyOfOpenPojo();
    for (int i = 0; i < GC_ATTEMPTS && openPojoLoader.get() != null; i++)
      collectGarbage();
    Assert.assertNull("OpenPojo's class loader is still reachable", openPojoLoader.get());
  }

  @Test
  public void aPrefixRegisteredAfterThePojoClassWasBuiltTakesEffect() {
    Assert.assertFalse(nameField().hasGetter());
    AttributeHelper.registerFieldPrefix("m");
    Assert.assertTrue(nameField().hasGetter());
    AttributeHelper.unregisterFieldPrefix("m");
    Assert.assertFalse(nameField().hasGetter());
  }

  @Test
  public void aPrefixRegisteredAfterThePojoClassWasBuiltTakesEffectUnderAValidatorsPrefixes() {
    ScopedConfiguration previous = scopedPrefix("x").enter();
    try {
      Assert.assertFalse(nameField().hasGetter());
      AttributeHelper.registerFieldPrefix("m");
      Assert.assertTrue(nameField().hasGetter());
      AttributeHelper.clearRegistry();
      Assert.assertFalse(nameField().hasGetter());
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  @Test
  public void clearingTheCacheClearsItUnderAValidatorsPrefixes() {
    ScopedConfiguration previous = scopedPrefix("x").enter();
    try {
      PojoClass first = PojoClassFactory.getPojoClass(APrefixedPojo.class);
      PojoCache.clear();
      Assert.assertNotSame(first, PojoClassFactory.getPojoClass(APrefixedPojo.class));
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  @Test
  public void aValidatorsPrefixesGetTheirOwnPojoClass() {
    Assert.assertFalse(titleField().hasGetter());
    ScopedConfiguration previous = scopedPrefix("x").enter();
    try {
      Assert.assertTrue(titleField().hasGetter());
    } finally {
      ScopedConfiguration.leave(previous);
    }
    Assert.assertFalse(titleField().hasGetter());
  }

  @Test
  public void replacingTheCoverageFilterServiceClearsTheCache() {
    ServiceRegistrar registrar = ServiceRegistrar.getInstance();
    PojoCoverageFilterService original = registrar.getPojoCoverageFilterService();
    PojoClass first = PojoClassFactory.getPojoClass(APrefixedPojo.class);
    try {
      registrar.setPojoCoverageFilterService(new DefaultPojoCoverageFilterService());
      Assert.assertNotSame(first, PojoClassFactory.getPojoClass(APrefixedPojo.class));
    } finally {
      registrar.setPojoCoverageFilterService(original);
    }
  }

  @Test
  public void aClassThatFailsToLinkIsLookedUpAgainWithoutBeingCached() throws Exception {
    Class<?> unlinkable = new IsolatedLoader().loadClass(AnUnlinkablePojo.class.getName());
    for (int lookup = 1; lookup <= 2; lookup++) {
      try {
        PojoClassFactory.getPojoClass(unlinkable);
      } catch (ReflectionException expected) {
        Assert.assertThat(expected.getMessage(), containsString("[" + AnUnlinkablePojo.class.getName() + "]"));
        continue;
      }
      Assert.fail("Lookup " + lookup + " returned a PojoClass for a class whose fields cannot be read");
    }
  }

  @Test
  public void registeringAPrefixAgainOrUnregisteringAnUnknownOneKeepsTheCache() {
    AttributeHelper.registerFieldPrefix("m");
    PojoClass first = PojoClassFactory.getPojoClass(APrefixedPojo.class);
    AttributeHelper.registerFieldPrefix("m");
    AttributeHelper.unregisterFieldPrefix("unknown");
    Assert.assertSame(first, PojoClassFactory.getPojoClass(APrefixedPojo.class));
  }

  @Test
  public void aPojoClassBuiltWhileTheCacheIsClearedIsReturnedButNotKept() {
    final PojoClass stale = PojoClassFactory.getPojoClass(String.class);
    PojoClass returned = PojoCache.getPojoClass(APrefixedPojo.class, type -> {
      PojoCache.clear();
      return stale;
    });
    Assert.assertSame(stale, returned);
    Assert.assertNull(PojoCache.getPojoClass(APrefixedPojo.class));
  }

  @Test
  public void aPojoClassCachedWhileAnotherIsBuiltIsTheOneReturnedAndKept() {
    final PojoClass winner = PojoClassFactory.getPojoClass(String.class);
    final PojoClass loser = PojoClassFactory.getPojoClass(Integer.class);
    PojoClass returned = PojoCache.getPojoClass(APrefixedPojo.class, type -> {
      PojoCache.getPojoClass(type, sameType -> winner);
      return loser;
    });
    Assert.assertSame(winner, returned);
    Assert.assertSame(winner, PojoCache.getPojoClass(APrefixedPojo.class));
  }

  @Test
  public void theBuilderIsNotCalledForACachedPojoClass() {
    PojoClass first = PojoClassFactory.getPojoClass(APrefixedPojo.class);
    Assert.assertSame(first, PojoCache.getPojoClass(APrefixedPojo.class, type -> {
      throw new AssertionError("built " + type + " again");
    }));
  }

  @Test
  public void aNullTheBuilderReturnsIsNotCached() {
    Assert.assertNull(PojoCache.getPojoClass(APrefixedPojo.class, type -> null));
    Assert.assertNull(PojoCache.getPojoClass(APrefixedPojo.class));
  }

  @Test
  public void clearingNoRegisteredPrefixesKeepsTheCache() {
    PojoClass first = PojoClassFactory.getPojoClass(APrefixedPojo.class);
    AttributeHelper.clearRegistry();
    Assert.assertSame(first, PojoClassFactory.getPojoClass(APrefixedPojo.class));
  }

  /**
   * A second copy of OpenPojo, in a loader of its own, looks up JDK classes on a thread of its own, so nothing on this
   * thread refers to it afterwards.
   */
  private static WeakReference<ClassLoader> lookUpJdkClassesWithAnotherCopyOfOpenPojo() throws Exception {
    final ClassLoader loader = new URLClassLoader(
        new URL[] { PojoClassFactory.class.getProtectionDomain().getCodeSource().getLocation() },
        ClassLoader.getSystemClassLoader().getParent());
    final Method getPojoClass =
        loader.loadClass(PojoClassFactory.class.getName()).getMethod("getPojoClass", Class.class);
    final Object[] failure = new Object[1];
    Thread lookUp = new Thread(new Runnable() {
      public void run() {
        try {
          for (Class<?> jdkClass : new Class<?>[] { Object.class, String.class, java.util.ArrayList.class })
            Assert.assertNotNull(getPojoClass.invoke(null, jdkClass));
        } catch (Throwable t) {
          failure[0] = t;
        }
      }
    });
    lookUp.setContextClassLoader(loader);
    lookUp.start();
    lookUp.join();
    if (failure[0] != null)
      throw new AssertionError(failure[0]);
    return new WeakReference<ClassLoader>(loader);
  }

  private static WeakReference<ClassLoader> loadAndLookUpInAThrowawayLoader() throws Exception {
    ClassLoader loader = new IsolatedLoader();
    Class<?> clazz = loader.loadClass(APrefixedPojo.class.getName());
    Assert.assertSame(clazz, PojoClassFactory.getPojoClass(clazz).getClazz());
    ScopedConfiguration previous = scopedPrefix("x").enter();
    try {
      Assert.assertSame(clazz, PojoClassFactory.getPojoClass(clazz).getClazz());
    } finally {
      ScopedConfiguration.leave(previous);
    }
    return new WeakReference<ClassLoader>(loader);
  }

  private static PojoField nameField() {
    return fieldNamed("mName");
  }

  private static PojoField titleField() {
    return fieldNamed("xTitle");
  }

  private static PojoField fieldNamed(String name) {
    for (PojoField field : PojoClassFactory.getPojoClass(APrefixedPojo.class).getPojoFields())
      if (field.getName().equals(name))
        return field;
    throw new AssertionError("No field " + name);
  }

  private static ScopedConfiguration scopedPrefix(String prefix) {
    return new ScopedConfiguration(Collections.<RandomGenerator>emptyList(), Collections.singletonList(prefix), null);
  }

  private static void collectGarbage() {
    for (int i = 0; i < 3; i++) {
      System.gc();
      try {
        Thread.sleep(10);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
  }

  private static class IsolatedLoader extends URLClassLoader {
    IsolatedLoader() {
      super(new URL[] { APrefixedPojo.class.getProtectionDomain().getCodeSource().getLocation() },
          ClassLoader.getSystemClassLoader().getParent());
    }
  }
}
