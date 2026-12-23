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

package com.openpojo.business.internal.cache;

import java.lang.reflect.Field;
import java.util.List;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.internal.utils.BusinessPojoHelper;
import com.openpojo.reflection.exception.ReflectionException;
import org.junit.Test;
import org.testng.Assert;

/**
 * @author oshoukry
 */
public class DefaultBusinessKeyFieldTest {

  @Test
  public void shouldFormatToString() {
    List<BusinessKeyField> businessKeyFieldList = BusinessPojoHelper.getBusinessKeyFields(AClassWithBusinessKeys.class);
    Assert.assertEquals(1, businessKeyFieldList.size());
    String expectedToString = "DefaultBusinessKeyField [isRequired=true, isComposite=false, isCaseSensitive=true, " +
        "field=private java.lang.String com.openpojo.business.internal.cache" +
        ".DefaultBusinessKeyFieldTest$AClassWithBusinessKeys.name]";
    Assert.assertEquals(expectedToString, businessKeyFieldList.get(0).toString());
  }

  @Test
  public void shouldSayWhetherTheFieldIsAnArray() throws Exception {
    Assert.assertTrue(new DefaultBusinessKeyField(AClassWithAnArrayKey.class.getDeclaredField("codes")).isArray());
    Assert.assertFalse(new DefaultBusinessKeyField(AClassWithBusinessKeys.class.getDeclaredField("name")).isArray());
  }

  @Test
  public void shouldReadTheValueOfAPrivateField() throws Exception {
    AClassWithBusinessKeys instance = new AClassWithBusinessKeys();
    instance.name = "a name";
    Assert.assertEquals("a name",
        new DefaultBusinessKeyField(AClassWithBusinessKeys.class.getDeclaredField("name")).get(instance));
  }

  @Test
  public void aFieldClosedAgainAfterwardsIsReportedWithWhatTheJdkSays() throws Exception {
    Field name = AClassWithBusinessKeys.class.getDeclaredField("name");
    BusinessKeyField key = new DefaultBusinessKeyField(name);
    name.setAccessible(false);
    try {
      key.get(new AClassWithBusinessKeys());
    } catch (ReflectionException expected) {
      Assert.assertTrue(expected.getCause() instanceof IllegalAccessException);
      Assert.assertEquals(expected.getCause().getMessage(), expected.getMessage());
      return;
    }
    Assert.fail("Read a private field that is not accessible");
  }

  @Test
  public void anInstanceOfAnotherClassIsReportedWithWhatTheJdkSays() throws Exception {
    BusinessKeyField key = new DefaultBusinessKeyField(AClassWithBusinessKeys.class.getDeclaredField("name"));
    try {
      key.get("not an instance of the class");
    } catch (ReflectionException expected) {
      Assert.assertTrue(expected.getCause() instanceof IllegalArgumentException);
      Assert.assertEquals(expected.getCause().getMessage(), expected.getMessage());
      return;
    }
    Assert.fail("Read the field of an instance of another class");
  }

  @Test
  public void noInstanceIsReportedAsAReflectionException() throws Exception {
    BusinessKeyField key = new DefaultBusinessKeyField(AClassWithBusinessKeys.class.getDeclaredField("name"));
    try {
      key.get(null);
    } catch (ReflectionException expected) {
      Assert.assertTrue(expected.getCause() instanceof NullPointerException);
      return;
    }
    Assert.fail("Read the field of no instance");
  }

  private static class AClassWithBusinessKeys {
    @BusinessKey
    private String name;
  }

  private static class AClassWithAnArrayKey {
    @BusinessKey
    private String[] codes;
  }
}
