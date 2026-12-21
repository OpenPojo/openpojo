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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.other.AChildOfBothDeclarations;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

public class AbstractMethodsTest {

  @Test
  public void anInheritedDefaultIsNotImplemented() {
    assertThat(namesOf(InheritsADefault.class), is(names()));
  }

  @Test
  public void aDefaultASubInterfaceReAbstractsIsImplemented() {
    assertThat(namesOf(InheritsAReAbstractedDefault.class), is(names("name")));
  }

  @Test
  public void aDefaultInASubInterfaceWinsOverTheAbstractMethodItOverrides() {
    assertThat(namesOf(InheritsAnAbstractMethodAndTheDefaultThatOverridesIt.class), is(names()));
  }

  @Test
  public void objectMethodsAnInterfaceRedeclaresAreNotImplemented() {
    assertThat(namesOf(InheritsRedeclaredObjectMethods.class), is(names()));
  }

  @Test
  public void anInterfaceMethodASuperclassImplementsIsNotImplemented() {
    assertThat(namesOf(InheritsAnImplementedInterfaceMethod.class), is(names()));
  }

  @Test
  public void aMethodAClassReAbstractsIsImplemented() {
    assertThat(namesOf(ReAbstractsAnImplementedMethod.class), is(names("name")));
  }

  @Test
  public void staticAndPrivateMethodsAreNotImplemented() {
    assertThat(namesOf(DeclaresStaticAndPrivateMethods.class), is(names("name")));
  }

  @Test
  public void aPackagePrivateMethodIsListedBesideTheMethodThatShadowsItFromAnotherPackage() {
    assertThat(namesOf(AChildOfBothDeclarations.class), is(names("declaredTwice", "declaredTwice")));
  }

  private static List<String> namesOf(Class<?> type) {
    List<String> names = new ArrayList<String>();
    for (Method method : AbstractMethods.of(type))
      names.add(method.getName());
    return names;
  }

  private static List<String> names(String... names) {
    List<String> list = new ArrayList<String>();
    for (String name : names)
      list.add(name);
    return list;
  }

  interface Named {
    String name();
  }

  interface DefaultNamed extends Named {
    default String name() {
      return "default";
    }
  }

  interface ReAbstractedNamed extends DefaultNamed {
    String name();
  }

  interface RedeclaredObjectMethods {
    String toString();

    boolean equals(Object other);

    int hashCode();
  }

  abstract static class InheritsADefault implements DefaultNamed {
  }

  abstract static class InheritsAReAbstractedDefault implements ReAbstractedNamed {
  }

  abstract static class InheritsAnAbstractMethodAndTheDefaultThatOverridesIt implements Named, DefaultNamed {
  }

  abstract static class InheritsRedeclaredObjectMethods implements RedeclaredObjectMethods {
  }

  abstract static class InheritsAnImplementedInterfaceMethod implements Named {
    public String name() {
      return "implemented";
    }
  }

  abstract static class ReAbstractsAnImplementedMethod extends InheritsAnImplementedInterfaceMethod {
    public abstract String name();
  }

  abstract static class DeclaresStaticAndPrivateMethods implements Named {
    static String aStaticMethod() {
      return "static";
    }

    private String aPrivateMethod() {
      return "private";
    }
  }
}
