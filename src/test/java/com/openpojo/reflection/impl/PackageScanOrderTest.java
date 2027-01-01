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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.utils.dummypackage.Persistable;
import com.openpojo.utils.dummypackage.Person;
import org.junit.Assert;
import org.junit.Test;

/**
 * The classes of a package scan come back sorted by name (#341). They used to come back in the order of a hash set,
 * which differed between JDK versions and JVM flags, so a validation run named a different first offender on CI than
 * on a developer's machine.
 */
public class PackageScanOrderTest {

  private static final String DUMMY_PACKAGE = Persistable.class.getPackage().getName();

  @Test
  public void getPojoClassesReturnsTheClassesOfAPackageSortedByName() {
    Assert.assertEquals(
        Arrays.asList(Persistable.class.getName(), Person.class.getName()),
        namesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE)));
  }

  @Test
  public void getPojoClassesRecursivelyReturnsTheClassesOfThePackageTreeSortedByName() {
    List<String> names = new ArrayList<String>();
    for (PojoClass pojoClass : PojoClassFactory.getPojoClassesRecursively(DUMMY_PACKAGE)) {
      names.add(pojoClass.getName());
    }
    List<String> sorted = new ArrayList<String>(names);
    Collections.sort(sorted);

    Assert.assertEquals(Arrays.asList(
        Persistable.class.getName(),
        Person.class.getName(),
        DUMMY_PACKAGE + ".level2.AnotherPerson",
        DUMMY_PACKAGE + ".level2.level3.YetAnotherPerson"), names);
    Assert.assertEquals("scan is not in name order", sorted, names);
  }

  @Test
  public void repeatedScansReturnTheSameOrder() {
    List<String> first = namesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE));
    for (int i = 0; i < 5; i++)
      Assert.assertEquals(first, namesOf(PojoClassFactory.getPojoClasses(DUMMY_PACKAGE)));
  }

  private static List<String> namesOf(final List<PojoClass> pojoClasses) {
    List<String> names = new ArrayList<String>();
    for (PojoClass pojoClass : pojoClasses) {
      names.add(pojoClass.getName());
    }
    return names;
  }
}
