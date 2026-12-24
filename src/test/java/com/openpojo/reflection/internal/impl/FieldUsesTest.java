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

package com.openpojo.reflection.internal.impl;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;

import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.internal.impl.sample.barename.MutableWithAWither;
import com.openpojo.reflection.internal.impl.sample.barename.notaccessors.ItemsWithASizeField;
import com.openpojo.reflection.internal.impl.sample.bytecode.ItemsWithASetSize;
import com.openpojo.reflection.internal.version.VersionFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.utils.classfile.ClassFileVersionLoader;
import org.junit.Assert;
import org.junit.Test;
import org.objectweb.asm.Opcodes;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.endsWith;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.junit.Assert.assertThat;

public class FieldUsesTest {

  @Test
  public void withASMAGetterIsSeenToReadTheField() throws Exception {
    assertThat(FieldUses.reads(field(MutableWithAWither.class, "name"), method(MutableWithAWither.class, "name")),
        is(true));
  }

  @Test
  public void withASMACountIsSeenNotToReadTheField() throws Exception {
    assertThat(FieldUses.reads(field(ItemsWithASizeField.class, "size"), method(ItemsWithASizeField.class, "size")),
        is(false));
  }

  @Test
  public void withASMAWitherIsSeenToWriteTheFieldAndATrimIsNot() throws Exception {
    assertThat(FieldUses.writes(field(MutableWithAWither.class, "name"),
        PojoMethodFactory.getMethod(MutableWithAWither.class, "name", String.class)), is(true));
    assertThat(FieldUses.writes(field(ItemsWithASetSize.class, "size"),
        PojoMethodFactory.getMethod(ItemsWithASetSize.class, "setSize", int.class)), is(false));
  }

  @Test
  public void withoutASMReadingFailsNamingTheMethodAndTheFix() throws Exception {
    boolean asmLoaded = false;
    try {
      FieldUses.reads(field(ItemsWithASizeField.class, "size"), method(ItemsWithASizeField.class, "size"), asmLoaded,
          VersionFactory.getVersion(null), false);
    } catch (ASMNotLoadedException expected) {
      assertThat(expected.getMessage(), containsString("[" + ItemsWithASizeField.class.getName() + ".size]"));
      assertThat(expected.getMessage(), containsString("ASM is not on the classpath"));
      assertThat(expected.getMessage(), containsString("withAccessorsCheckedByBytecode()"));
      return;
    }
    Assert.fail("Reading without ASM did not fail");
  }

  @Test
  public void withoutASMWritingFailsNamingTheSetter() throws Exception {
    boolean asmLoaded = false;
    try {
      FieldUses.writes(field(ItemsWithASetSize.class, "size"),
          PojoMethodFactory.getMethod(ItemsWithASetSize.class, "setSize", int.class), asmLoaded,
          VersionFactory.getVersion(null), false);
    } catch (ASMNotLoadedException expected) {
      assertThat(expected.getMessage(), containsString("[" + ItemsWithASetSize.class.getName() + ".setSize] to tell"
          + " whether it is the setter of field [size]"));
      assertThat(expected.getMessage(), containsString("ASM is not on the classpath"));
      return;
    }
    Assert.fail("Writing without ASM did not fail");
  }

  @Test
  public void withAnASMOtherThan9ReadingFailsNamingTheVersionFound() throws Exception {
    boolean asmLoaded = true;
    try {
      FieldUses.reads(field(ItemsWithASizeField.class, "size"), method(ItemsWithASizeField.class, "size"), asmLoaded,
          VersionFactory.getVersion("7.3.1"), false);
    } catch (ASMNotLoadedException expected) {
      assertThat(expected.getMessage(), containsString("found [7.3.1] of ASM"));
      assertThat(expected.getMessage(), not(containsString("not on the classpath")));
      return;
    }
    Assert.fail("Reading with ASM 7 did not fail");
  }

  /**
   * OpenPojo in a parent class loader without ASM, ASM only in the thread's context class loader, its child.
   */
  @Test
  public void whenOnlyTheContextClassLoaderSeesASMReadingFails() throws Exception {
    URL openPojo = PojoMethodFactory.class.getProtectionDomain().getCodeSource().getLocation();
    URL samples = MutableWithAWither.class.getProtectionDomain().getCodeSource().getLocation();
    URL asm = Opcodes.class.getProtectionDomain().getCodeSource().getLocation();
    URLClassLoader withoutASM = new URLClassLoader(new URL[] { openPojo, samples },
        ClassLoader.getSystemClassLoader().getParent());
    URLClassLoader withASM = new URLClassLoader(new URL[] { asm }, withoutASM);
    Thread thread = Thread.currentThread();
    ClassLoader contextClassLoader = thread.getContextClassLoader();
    thread.setContextClassLoader(withASM);
    try {
      Class<?> sample = withoutASM.loadClass(MutableWithAWither.class.getName());
      Object getter = withoutASM.loadClass(PojoMethodFactory.class.getName())
          .getMethod("getMethod", Class.class, String.class, Class[].class)
          .invoke(null, sample, "name", new Class<?>[0]);
      Method reads = withoutASM.loadClass(FieldUses.class.getName())
          .getDeclaredMethod("reads", Field.class, withoutASM.loadClass(PojoMethod.class.getName()));
      reads.setAccessible(true);

      reads.invoke(null, sample.getDeclaredField("name"), getter);
      Assert.fail("Reading with ASM out of OpenPojo's reach did not fail");
    } catch (InvocationTargetException e) {
      assertThat(e.getCause().getClass().getName(), is(ASMNotLoadedException.class.getName()));
      assertThat(e.getCause().getMessage(), containsString("out of the reach of OpenPojo's class loader"));
    } finally {
      thread.setContextClassLoader(contextClassLoader);
      withASM.close();
      withoutASM.close();
    }
  }

  @Test
  public void aLinkageErrorThatDoesNotNameASMIsReportedAsItIs() {
    LinkageError cannotLinkASM = new IncompatibleClassChangeError("Found interface X, but class was expected");

    ASMNotLoadedException failure = FieldUses.cannotLink("Cannot read: ", cannotLinkASM);

    assertThat(failure.getMessage(), containsString("Found interface X, but class was expected"));
    assertThat(failure.getMessage(), not(containsString("out of the reach")));
    assertThat(failure.getCause(), sameInstance((Throwable) cannotLinkASM));
  }

  @Test
  public void aLinkageErrorThatNamesASMIsReportedAsASMOutOfReach() {
    LinkageError cannotLinkASM = new NoClassDefFoundError("org/objectweb/asm/ClassVisitor");

    ASMNotLoadedException failure = FieldUses.cannotLink("Cannot read: ", cannotLinkASM);

    assertThat(failure.getMessage(), containsString("out of the reach of OpenPojo's class loader"));
    assertThat(failure.getCause(), sameInstance((Throwable) cannotLinkASM));
  }

  @Test
  public void aClassASMCannotOpenIsRefusedNamingTheAccessorTheFieldAndTheWayOut() throws Exception {
    Class<?> newer = new ClassFileVersionLoader(99, MutableWithAWither.class).copyOf(MutableWithAWither.class);

    try {
      FieldUses.reads(field(newer, "name"), method(newer, "name"));
    } catch (ASMReadException expected) {
      assertThat(expected.getMessage(), startsWith("Cannot read the bytecode of [" + MutableWithAWither.class.getName()
          + ".name] to tell whether it is the getter of field [name]: Cannot open [class "
          + MutableWithAWither.class.getName() + "] with ASM ["));
      assertThat(expected.getMessage(), endsWith(". Put an ASM 9 that reads this class file on the test classpath,"
          + " or validate without withAccessorsCheckedByBytecode()"));
      assertThat(expected.getCause(), instanceOf(ASMReadException.class));
      return;
    }
    Assert.fail("A class ASM cannot open was read");
  }

  private static Field field(Class<?> clazz, String name) throws NoSuchFieldException {
    return clazz.getDeclaredField(name);
  }

  private static PojoMethod method(Class<?> clazz, String name) {
    return PojoMethodFactory.getMethod(clazz, name);
  }
}
