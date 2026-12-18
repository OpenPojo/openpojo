/*
 * Copyright (c) 2010-2018 Osman Shoukry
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

package com.openpojo.reflection.java.bytecode;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMDetector;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.java.bytecode.asm.ASMService;
import com.openpojo.reflection.java.runtime.JavaTypes;
import com.openpojo.reflection.java.version.Version;
import com.openpojo.reflection.java.version.VersionFactory;

/**
 * This factory is to be used to generate a subclass for a given PojoClass.
 *
 * @author oshoukry
 */
public class ByteCodeFactory {
  private static final Logger LOGGER = LoggerFactory.getLogger(ByteCodeFactory.class);
  /** The oldest ASM OpenPojo accepts: the subclass generator uses the ASM9 API. */
  private static final Version ASM_MIN_VERSION = VersionFactory.getVersion("9.0");
  /** The first ASM release that is not accepted: the generator is written against the ASM 9 API. */
  private static final Version ASM_NEXT_MAJOR_VERSION = VersionFactory.getVersion("10");

  private static final boolean ASM_LOADED = ASMDetector.getInstance().isASMLoaded();
  private static final Version ASM_VERSION = ASMDetector.getInstance().getVersion();
  private static final boolean ASM_IS_ASM9 = ASM_LOADED && ASMDetector.getInstance().isASM9();


  public static <T> Class<? extends T> getSubClass(Class<T> clazz) {
    if (isNull(clazz) || isAnInterface(clazz) || isAnEnum(clazz) || isPrimitive(clazz) || isAnArray(clazz) || isFinal(clazz)) {
      LOGGER.error("Invalid request to generate a subclass for [{0}], argument must be [not null, not an interface, not an" +
          " enum, not primitive, not an array or a final class", clazz);
      return null;
    }

    if (JavaTypes.isSealed(clazz)) {
      LOGGER.error("Cannot generate a subclass for sealed class [{0}]: the JVM only loads the subclasses it permits."
          + " Test one of its permitted subclasses instead.", clazz);
      return null;
    }

    verifyASM(clazz, ASM_LOADED, ASM_VERSION, ASM_IS_ASM9);

    LOGGER.info("Generating subclass for class [{0}]", clazz);
    return ASMService.getInstance().createSubclassFor(clazz);
  }

  /**
   * Picks a subclass to instantiate a sealed class or interface from: a concrete permitted subclass, or the
   * resolution of a sealed permitted subclass. Returns null when none of the permitted subclasses can be instantiated.
   */
  @SuppressWarnings("unchecked")
  public static <T> Class<? extends T> getPermittedSubclass(final Class<T> sealed) {
    final List<Class<? extends T>> candidates = new ArrayList<Class<? extends T>>();
    for (final Class<?> permitted : JavaTypes.getPermittedSubclasses(sealed)) {
      if (JavaTypes.isSealed(permitted)) {
        final Class<? extends T> resolved = getPermittedSubclass((Class<T>) permitted);
        if (resolved != null)
          candidates.add(resolved);
      } else if (!permitted.isInterface() && !Modifier.isAbstract(permitted.getModifiers()) && !permitted.isEnum()) {
        candidates.add((Class<? extends T>) permitted);
      }
    }
    if (candidates.isEmpty())
      return null;
    return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
  }

  /**
   * An ASM whose version cannot be read, because its jar's manifest names none, is accepted when its API is that of ASM 9.
   */
  static void verifyASM(Class<?> clazz, boolean asmLoaded, Version asmVersion, boolean asmIsASM9) {
    if (!asmLoaded)
      throw ASMNotLoadedException.getInstance(cannotSubclass(clazz) + "ASM is not on the classpath. Add "
          + supportedASM() + ", to the test classpath");

    boolean versionUnreadable = asmVersion.getVersion() == null;
    if (versionUnreadable ? !asmIsASM9 : !isSupported(asmVersion)) {
      String found = versionUnreadable ? "an unreadable version" : asmVersion.getVersion();
      throw ASMNotLoadedException.getInstance(cannotSubclass(clazz) + "found [" + found + "] of ASM. Replace it with "
          + supportedASM());
    }
  }

  private static boolean isSupported(Version asmVersion) {
    return ASM_MIN_VERSION.compareTo(asmVersion) <= 0 && ASM_NEXT_MAJOR_VERSION.compareTo(asmVersion) > 0;
  }

  private static String cannotSubclass(Class<?> clazz) {
    return "Cannot generate a subclass of [" + clazz.getName() + "]: ";
  }

  private static String supportedASM() {
    return "org.ow2.asm:asm " + ASM_MIN_VERSION.getVersion() + " or later, before " + ASM_NEXT_MAJOR_VERSION.getVersion();
  }

  private static <T> boolean isNull(Class<T> clazz) {
    return clazz == null;
  }

  private static <T> boolean isAnInterface(Class<T> clazz) {
    return Modifier.isInterface(clazz.getModifiers());
  }

  private static <T> boolean isAnEnum(Class<T> clazz) {
    return clazz.isEnum();
  }

  private static <T> boolean isPrimitive(Class<T> clazz) {
    return clazz.isPrimitive();
  }

  private static <T> boolean isAnArray(Class<T> clazz) {
    return clazz.isArray();
  }

  private static <T> boolean isFinal(Class<T> clazz) {
    return Modifier.isFinal(clazz.getModifiers());
  }

  private ByteCodeFactory() {
    throw new UnsupportedOperationException(ByteCodeFactory.class.getName() + " should not be constructed!");
  }
}
