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

package com.openpojo.issues.issue81;

import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class IssueTest {
  /**
   * This is the main issue experienced: TestNG holds classes that cannot be loaded without Ant, Guice or SnakeYAML,
   * and enumerating its packages goes on without them. What asking for the PojoClass of such a class does is in
   * UnloadableClassTest.
   */
  @Test
  public void shouldNotThrowNoClassDefFoundError() {
    final Package aPackage = org.testng.Assert.class.getPackage();
    final String packageName = aPackage.getName();
    List<PojoClass> pojoClasses = PojoClassFactory.getPojoClassesRecursively(packageName);
    Assert.assertTrue("Should have found some classes", pojoClasses.size() > 0);
  }
}
