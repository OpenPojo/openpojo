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

package com.openpojo.validation.test.impl;

import java.io.Serializable;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.testng.ISuite;

/**
 * The tester asks what kind of type a field has, not for the type's PojoClass, which a type may not have: asking for
 * it throws since #294. TestNG's ISuite is such a type here: one of its methods takes a type of Guice, which is not on
 * the class path of these tests.
 */
public class SerializableTesterUnreadableFieldTypeTest {

  public static class Report implements Serializable {
    private static final long serialVersionUID = 1L;

    private final transient ISuite suite = null;
    private String title;

    public ISuite getSuite() {
      return suite;
    }

    public String getTitle() {
      return title;
    }

    public void setTitle(String title) {
      this.title = title;
    }
  }

  @Before
  public void theFieldTypeHasNoPojoClass() {
    try {
      PojoClassFactory.getPojoClass(ISuite.class);
    } catch (ReflectionException expected) {
      return;
    }
    Assert.fail("ISuite has a PojoClass on this class path, so these tests show nothing");
  }

  @Test
  public void aFieldOfATypeWithoutAPojoClassDoesNotStopTheTester() {
    new SerializableTester().run(PojoClassFactory.getPojoClass(Report.class));
  }

  @Test
  public void theStrictTesterPassesOverATransientFieldOfSuchAType() {
    new SerializableTester(true).run(PojoClassFactory.getPojoClass(Report.class));
  }
}
