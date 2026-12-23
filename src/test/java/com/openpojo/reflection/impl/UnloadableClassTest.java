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

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.utils.samplejar.SampleJar;
import com.openpojo.utils.unloadable.WithoutVendor;
import com.openpojo.utils.unloadable.identity.Child;
import com.openpojo.utils.unloadable.identity.Parent;
import org.junit.Assert;
import org.junit.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;

/**
 * A class whose fields, methods or constructors name a type that is missing at run time has no PojoClass: asking for
 * one fails, naming the class and the missing type (#294). It was logged and returned as null.
 */
public class UnloadableClassTest {
  private static final String MISSING_FROM_THE_SAMPLE_JAR = "com/failtoload/DeleteMeClass";

  @Test
  public void aClassWithAFieldOfAMissingTypeIsNamedWithTheMissingType() throws Exception {
    assertCannotBeLoaded(SampleJar.getURLClassLoader().loadClass("com.failtoload.AClassWithFieldMissing"),
        MISSING_FROM_THE_SAMPLE_JAR);
  }

  @Test
  public void aClassWithAMethodReturningAMissingTypeIsNamedWithTheMissingType() throws Exception {
    assertCannotBeLoaded(SampleJar.getURLClassLoader().loadClass("com.failtoload.AClassWithMethodReturningMissing"),
        MISSING_FROM_THE_SAMPLE_JAR);
  }

  @Test
  public void aClassWithAMethodTakingAMissingTypeIsNamedWithTheMissingType() throws Exception {
    assertCannotBeLoaded(SampleJar.getURLClassLoader().loadClass("com.failtoload.AClassWithMethodParameterMissing"),
        MISSING_FROM_THE_SAMPLE_JAR);
  }

  @Test
  public void aParentThatCannotBeLoadedIsNotTakenForTheTopOfTheHierarchy() throws Exception {
    PojoClass child = PojoClassFactory.getPojoClass(new WithoutVendor().loadClass(Child.class.getName()));
    try {
      child.getSuperClass();
    } catch (ReflectionException expected) {
      Assert.assertThat(expected.getMessage(), containsString("[" + Parent.class.getName() + "]"));
      Assert.assertThat(expected.getMessage(), containsString("vendor/Money"));
      return;
    }
    Assert.fail("The parent's fields cannot be read, so it has no PojoClass");
  }

  @Test
  public void withEveryTypePresentTheSameClassesLoad() {
    PojoClass child = PojoClassFactory.getPojoClass(Child.class);
    Assert.assertSame(Parent.class, child.getSuperClass().getClazz());
  }

  private static void assertCannotBeLoaded(Class<?> clazz, String missingType) {
    try {
      PojoClassFactory.getPojoClass(clazz);
    } catch (ReflectionException expected) {
      Assert.assertThat(expected.getMessage(), containsString("[" + clazz.getName() + "]"));
      Assert.assertThat(expected.getMessage(), containsString(missingType));
      Assert.assertThat(expected.getCause(), instanceOf(NoClassDefFoundError.class));
      return;
    }
    Assert.fail("Expected a ReflectionException for " + clazz.getName());
  }
}
