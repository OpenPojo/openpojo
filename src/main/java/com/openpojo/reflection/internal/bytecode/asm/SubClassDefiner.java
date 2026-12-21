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

package com.openpojo.reflection.internal.bytecode.asm;

import java.lang.invoke.MethodHandles;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.ProtectionDomain;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.runtime.Accessibility;

/**
 * Defines a generated subclass next to its parent: in the parent's class loader and runtime package, so it can extend a
 * non-public class and implement package-private abstract methods. On Java 9 and later it uses
 * MethodHandles.privateLookupIn(..).defineClass(..). Java 8 has neither, so there it calls ClassLoader.defineClass
 * reflectively, which Java 8 allows. When the parent's package is out of reach, the subclass goes in a child of the
 * parent's loader instead, which can extend only what is public or protected.
 */
abstract class SubClassDefiner {
  private static final Method PRIVATE_LOOKUP_IN = methodOrNull(MethodHandles.class, "privateLookupIn", Class.class,
      MethodHandles.Lookup.class);
  private static final Method LOOKUP_DEFINE_CLASS = methodOrNull(MethodHandles.Lookup.class, "defineClass",
      byte[].class);
  private static final Method GET_MODULE = methodOrNull(Class.class, "getModule");
  private static final Method MODULE_CAN_READ = GET_MODULE == null ? null
      : methodOrNull(GET_MODULE.getReturnType(), "canRead", GET_MODULE.getReturnType());
  private static final Method MODULE_GET_NAME = GET_MODULE == null ? null
      : methodOrNull(GET_MODULE.getReturnType(), "getName");
  private static final Map<ClassLoader, WeakReference<SubClassLoader>> SUB_CLASS_LOADERS =
      new WeakHashMap<ClassLoader, WeakReference<SubClassLoader>>();

  private final String whyOutsideParentPackage;

  private SubClassDefiner(String whyOutsideParentPackage) {
    this.whyOutsideParentPackage = whyOutsideParentPackage;
  }

  /**
   * @param parent             the class to extend.
   * @param generatedClassName the name the subclass is given.
   * @return a definer that puts the subclass in the parent's runtime package when it can, otherwise in a child of the
   * parent's loader.
   */
  static SubClassDefiner forParent(Class<?> parent, String generatedClassName) {
    if (RuntimePackage.isJdkOnly(parent.getName()))
      return inChildLoader(parent, "only the JDK may define classes in java.* packages");
    if (!RuntimePackage.of(generatedClassName).equals(RuntimePackage.of(parent)))
      return inChildLoader(parent, "the subclass is named [" + generatedClassName + "], outside that package");
    String whyItCannotCallOpenPojo = whyItCannotCallOpenPojo(parent.getClassLoader());
    if (whyItCannotCallOpenPojo != null)
      return inChildLoader(parent, whyItCannotCallOpenPojo);
    if (PRIVATE_LOOKUP_IN != null && LOOKUP_DEFINE_CLASS != null)
      return throughLookup(parent);
    return throughClassLoader(parent);
  }

  static SubClassDefiner throughLookup(Class<?> parent) {
    Object privateLookup;
    try {
      privateLookup = PRIVATE_LOOKUP_IN.invoke(null, parent, MethodHandles.lookup());
    } catch (InvocationTargetException refused) {
      if (!(refused.getCause() instanceof IllegalAccessException))
        throw ReflectionException.getInstance("Failed to look up [" + parent.getName() + "]", refused.getCause());
      String flag = Accessibility.addOpensFlag(parent);
      return inChildLoader(parent, "its module does not open that package to OpenPojo"
          + (flag == null ? "" : "; start the test JVM with [" + flag + "]"));
    } catch (IllegalAccessException unexpected) {
      throw ReflectionException.getInstance("Failed to look up [" + parent.getName() + "]", unexpected);
    }
    Object parentModule = invoke(GET_MODULE, parent);
    Object openPojoModule = invoke(GET_MODULE, SubClassDefiner.class);
    if (!(Boolean) invoke(MODULE_CAN_READ, parentModule, openPojoModule))
      return inChildLoader(parent, "its module does not read OpenPojo's; start the test JVM with [--add-reads "
          + moduleName(parentModule) + "=" + moduleName(openPojoModule) + "]");
    return new LookupDefiner(privateLookup, parent.getClassLoader());
  }

  private static String moduleName(Object module) {
    String name = (String) invoke(MODULE_GET_NAME, module);
    return name == null ? "ALL-UNNAMED" : name;
  }

  static SubClassDefiner throughClassLoader(Class<?> parent) {
    if (parent.getClassLoader() == null || ClassLoaderDefineClass.METHOD == null)
      return inChildLoader(parent, "this JVM does not let OpenPojo define a class in its class loader");
    return new ClassLoaderDefiner(parent.getClassLoader(), parent.getProtectionDomain());
  }

  static SubClassDefiner inChildLoader(Class<?> parent, String whyOutsideParentPackage) {
    return new ChildLoaderDefiner(parent.getClassLoader(), whyOutsideParentPackage);
  }

  /**
   * @return true when the subclass is defined in its parent's runtime package.
   */
  boolean isInParentPackage() {
    return whyOutsideParentPackage == null;
  }

  /**
   * @return why the subclass cannot be defined in its parent's runtime package, or null when it is.
   */
  String whyOutsideParentPackage() {
    return whyOutsideParentPackage;
  }

  abstract Class<?> define(String className, byte[] byteCode);

  private static String whyItCannotCallOpenPojo(ClassLoader loader) {
    Class<?> randomFactory;
    try {
      randomFactory = Class.forName(RandomFactory.class.getName(), false, loader);
    } catch (ClassNotFoundException notVisible) {
      return "its class loader [" + loader + "] does not see OpenPojo; load OpenPojo with that loader";
    } catch (LinkageError notLoadable) {
      return "its class loader [" + loader + "] cannot load OpenPojo (" + notLoadable + ")";
    }
    if (randomFactory == RandomFactory.class)
      return null;
    return "its class loader [" + loader + "] sees another copy of OpenPojo, from ["
        + randomFactory.getProtectionDomain().getCodeSource() + "]; keep one OpenPojo on the class path";
  }

  private static Object invoke(Method method, Object target, Object... arguments) {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failed) {
      Throwable cause = failed.getCause();
      if (cause instanceof RuntimeException)
        throw (RuntimeException) cause;
      if (cause instanceof Error)
        throw (Error) cause;
      throw ReflectionException.getInstance("Failed to call [" + method + "]", cause);
    } catch (IllegalAccessException refused) {
      throw ReflectionException.getInstance("Failed to call [" + method + "]", refused);
    }
  }

  private static Method methodOrNull(Class<?> type, String name, Class<?>... parameterTypes) {
    try {
      return type.getMethod(name, parameterTypes);
    } catch (NoSuchMethodException notOnThisJdk) {
      return null;
    }
  }

  private static final class LookupDefiner extends SubClassDefiner {
    private static final Map<ClassLoader, Map<String, String>> FAILED_TO_LINK =
        new WeakHashMap<ClassLoader, Map<String, String>>();

    private final Object privateLookup;
    private final ClassLoader loader;

    private LookupDefiner(Object privateLookup, ClassLoader loader) {
      super(null);
      this.privateLookup = privateLookup;
      this.loader = loader;
    }

    /**
     * From Java 15 a lookup links the class it defines, and a class that fails verification stays in the loader, which
     * then refuses it as a duplicate. So a later attempt to define it there reports the first failure instead.
     * <p>
     * This covers verification failures only. A VerifyError almost always comes from verification, after the class is
     * in the loader; the class is then looked up to make sure. The lookup goes through the loader, which may ask its
     * parent and then hold the parent's class of that name, so it is not made after other errors: most come before
     * the class exists, and a duplicate means a class of that name was there already. A rarer error that also comes
     * after the class is in the loader, such as a loader constraint violation, is not remembered, and a later attempt
     * reports a duplicate.
     * <p>
     * Checking for an earlier failure and defining the class are not one step: ASMService defines one subclass of a
     * class at a time, and the subclass's name comes from the class.
     *
     * @throws ReflectionException when an earlier attempt left a class of that name in the loader, unlinked.
     */
    @Override
    Class<?> define(String className, byte[] byteCode) {
      String earlierFailure = earlierFailureToLink(loader, className);
      if (earlierFailure != null)
        throw ReflectionException.getInstance("Failed to define [" + className + "] in [" + loader + "] earlier, so"
            + " it cannot be defined there again: " + earlierFailure);
      try {
        return (Class<?>) invoke(LOOKUP_DEFINE_CLASS, privateLookup, (Object) byteCode);
      } catch (VerifyError failure) {
        if (isKeptBy(loader, className))
          rememberFailureToLink(loader, className, failure);
        throw failure;
      }
    }

    private static boolean isKeptBy(ClassLoader loader, String className) {
      try {
        return Class.forName(className, false, loader).getClassLoader() == loader;
      } catch (ClassNotFoundException notKept) {
        return false;
      } catch (LinkageError notKept) {
        return false;
      }
    }

    private static String earlierFailureToLink(ClassLoader loader, String className) {
      synchronized (FAILED_TO_LINK) {
        Map<String, String> failures = FAILED_TO_LINK.get(loader);
        return failures == null ? null : failures.get(className);
      }
    }

    /**
     * Keeps the failure's text, not the failure: its stack could hold the loader's classes, and so the loader.
     */
    private static void rememberFailureToLink(ClassLoader loader, String className, VerifyError failure) {
      synchronized (FAILED_TO_LINK) {
        Map<String, String> failures = FAILED_TO_LINK.get(loader);
        if (failures == null) {
          failures = new HashMap<String, String>();
          FAILED_TO_LINK.put(loader, failures);
        }
        failures.put(className, failure.toString());
      }
    }
  }

  private static final class ClassLoaderDefiner extends SubClassDefiner {
    private final ClassLoader loader;
    private final ProtectionDomain protectionDomain;

    private ClassLoaderDefiner(ClassLoader loader, ProtectionDomain protectionDomain) {
      super(null);
      this.loader = loader;
      this.protectionDomain = protectionDomain;
    }

    @Override
    Class<?> define(String className, byte[] byteCode) {
      return (Class<?>) invoke(ClassLoaderDefineClass.METHOD, loader, className, byteCode, 0, byteCode.length,
          protectionDomain);
    }
  }

  private static final class ChildLoaderDefiner extends SubClassDefiner {
    private final ClassLoader parentLoader;

    private ChildLoaderDefiner(ClassLoader parentLoader, String whyOutsideParentPackage) {
      super(whyOutsideParentPackage);
      this.parentLoader = parentLoader;
    }

    @Override
    Class<?> define(String className, byte[] byteCode) {
      return subClassLoaderFor(parentLoader).define(className, byteCode);
    }

    private static SubClassLoader subClassLoaderFor(ClassLoader parentLoader) {
      synchronized (SUB_CLASS_LOADERS) {
        WeakReference<SubClassLoader> cached = SUB_CLASS_LOADERS.get(parentLoader);
        SubClassLoader loader = cached == null ? null : cached.get();
        if (loader == null) {
          loader = new SubClassLoader(parentLoader);
          SUB_CLASS_LOADERS.put(parentLoader, new WeakReference<SubClassLoader>(loader));
        }
        return loader;
      }
    }
  }

  private static final class ClassLoaderDefineClass {
    private static final Method METHOD = openDefineClass();

    private static Method openDefineClass() {
      try {
        Method defineClass = ClassLoader.class.getDeclaredMethod("defineClass", String.class, byte[].class, int.class,
            int.class, ProtectionDomain.class);
        return Accessibility.trySetAccessible(defineClass) ? defineClass : null;
      } catch (NoSuchMethodException notOnThisJdk) {
        return null;
      }
    }
  }
}
