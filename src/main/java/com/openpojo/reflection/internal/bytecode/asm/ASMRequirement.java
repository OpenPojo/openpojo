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

import com.openpojo.reflection.internal.version.Version;
import com.openpojo.reflection.internal.version.VersionFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;

import static com.openpojo.reflection.java.bytecode.asm.ASMException.asmNotLoadedException;

/**
 * The ASM versions OpenPojo works with, for a generated subclass and for reading bytecode: 9.0 or later, before 10.
 * <br>
 * This class is internal to OpenPojo and may change.
 */
public final class ASMRequirement {
  private static final Version MIN_VERSION = VersionFactory.getVersion("9.0");
  /** The first ASM release that is not accepted: OpenPojo is written against the ASM 9 API. */
  private static final Version NEXT_MAJOR_VERSION = VersionFactory.getVersion("10");

  /** What ASMDetector finds, read once. */
  private static final class Found {
    private static final boolean ASM_LOADED = ASMDetector.getInstance().isASMLoaded();
    private static final Version ASM_VERSION = ASMDetector.getInstance().getVersion();
    private static final boolean ASM_IS_ASM9 = ASM_LOADED && ASMDetector.getInstance().isASM9();
  }

  private ASMRequirement() {
    throw new UnsupportedOperationException(ASMRequirement.class.getName() + " should not be constructed!");
  }

  /**
   * Requires the ASM on the classpath to be one OpenPojo works with.
   *
   * @param cannot
   *     what cannot be done without ASM, ending with ": ".
   * @param orElse
   *     what else to do, appended to the message: empty, or starting with ", or ".
   * @throws ASMNotLoadedException
   *     when ASM is missing, or of another version.
   */
  public static void require(String cannot, String orElse) {
    require(cannot, orElse, Found.ASM_LOADED, Found.ASM_VERSION, Found.ASM_IS_ASM9);
  }

  /**
   * An ASM whose version cannot be read, because its jar's manifest names none, is accepted when its API is that of
   * ASM 9.
   *
   * @param cannot
   *     what cannot be done without ASM, ending with ": ".
   * @param orElse
   *     what else to do, appended to the message: empty, or starting with ", or ".
   * @param asmLoaded
   *     whether ASM is on the classpath.
   * @param asmVersion
   *     the version of ASM found.
   * @param asmIsASM9
   *     whether ASM has the API of ASM 9.
   * @throws ASMNotLoadedException
   *     when ASM is missing, or of another version.
   */
  public static void require(String cannot, String orElse, boolean asmLoaded, Version asmVersion, boolean asmIsASM9) {
    if (!asmLoaded)
      throw asmNotLoadedException(cannot + "ASM is not on the classpath. Add " + supported()
          + ", to the test classpath" + orElse);

    final boolean versionUnreadable = asmVersion.getVersion() == null;
    if (versionUnreadable ? !asmIsASM9 : !isSupported(asmVersion)) {
      final String found = versionUnreadable ? "an unreadable version" : asmVersion.getVersion();
      throw asmNotLoadedException(cannot + "found [" + found + "] of ASM. Replace it with " + supported()
          + orElse);
    }
  }

  private static boolean isSupported(Version asmVersion) {
    return MIN_VERSION.compareTo(asmVersion) <= 0 && NEXT_MAJOR_VERSION.compareTo(asmVersion) > 0;
  }

  private static String supported() {
    return "org.ow2.asm:asm " + MIN_VERSION.getVersion() + " or later, before " + NEXT_MAJOR_VERSION.getVersion();
  }
}
