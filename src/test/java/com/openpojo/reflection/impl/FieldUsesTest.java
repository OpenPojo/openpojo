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

package com.openpojo.reflection.impl;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;

import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.impl.sample.barename.notaccessors.ItemsWithASizeField;
import com.openpojo.reflection.impl.sample.barename.notaccessors.MutableWithAWither;
import org.junit.Test;
import org.objectweb.asm.Opcodes;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class FieldUsesTest {

  @Test
  public void withASMAWitherIsSeenToLeaveTheFieldAlone() throws Exception {
    assertThat(FieldUses.mayWrite(nameField(), wither()), is(false));
    assertThat(FieldUses.mayRead(nameField(), PojoMethodFactory.getMethod(MutableWithAWither.class, "name")), is(true));
  }

  @Test
  public void withoutASMEveryMethodIsTakenToUseTheField() throws Exception {
    boolean asmUsable = false;
    assertThat(FieldUses.mayWrite(nameField(), wither(), asmUsable), is(true));
  }

  @Test
  public void withASMACountIsSeenNotToReadTheField() throws Exception {
    assertThat(FieldUses.mayRead(sizeField(), size()), is(false));
  }

  @Test
  public void withoutASMEveryMethodIsTakenToReadTheField() throws Exception {
    boolean asmUsable = false;
    assertThat(FieldUses.mayRead(sizeField(), size(), asmUsable), is(true));
  }

  /**
   * OpenPojo in a parent class loader without ASM, ASM only in the thread's context class loader, its child.
   */
  @Test
  public void whenOnlyTheContextClassLoaderSeesASMEveryMethodIsTakenToUseTheField() throws Exception {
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
      Object pojoClass = withoutASM.loadClass(PojoClassFactory.class.getName())
          .getMethod("getPojoClass", Class.class).invoke(null, sample);

      Object name = ((List<?>) pojoClass.getClass().getMethod("getPojoFields").invoke(pojoClass)).get(0);
      Method hasSetter = name.getClass().getMethod("hasSetter");
      hasSetter.setAccessible(true);
      assertThat(hasSetter.invoke(name), is((Object) true));
    } catch (InvocationTargetException e) {
      throw new AssertionError("Building the PojoClass failed with " + e.getCause(), e.getCause());
    } finally {
      thread.setContextClassLoader(contextClassLoader);
      withASM.close();
      withoutASM.close();
    }
  }

  private static Field sizeField() throws NoSuchFieldException {
    return ItemsWithASizeField.class.getDeclaredField("size");
  }

  private static PojoMethod size() {
    return PojoMethodFactory.getMethod(ItemsWithASizeField.class, "size");
  }

  private static Field nameField() throws NoSuchFieldException {
    return MutableWithAWither.class.getDeclaredField("name");
  }

  private static PojoMethod wither() {
    return PojoMethodFactory.getMethod(MutableWithAWither.class, "name", String.class);
  }
}
