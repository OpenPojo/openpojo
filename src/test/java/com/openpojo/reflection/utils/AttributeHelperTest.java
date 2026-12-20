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

package com.openpojo.reflection.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.random.RandomGenerator;
import com.openpojo.registry.internal.ScopedConfiguration;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

public class AttributeHelperTest {

  @Before
  @After
  public void clearRegisteredPrefixes() {
    AttributeHelper.clearRegistry();
  }

  @Test
  public void getAttributeNameIsRemoved() {
    for (Method method : AttributeHelper.class.getDeclaredMethods()) {
      if (method.getName().equals("getAttributeName") && Arrays.equals(method.getParameterTypes(),
          new Class<?>[] { Field.class }))
        Assert.fail("AttributeHelper.getAttributeName(Field) should be removed, use getFieldNameVariations: " + method);
    }
  }

  @Test
  public void aFieldWithoutAPrefixHasOneVariation() throws NoSuchFieldException {
    Field name = AClassWithAPrefixedField.class.getDeclaredField("name");
    Assert.assertEquals(Collections.singletonList("Name"), AttributeHelper.getFieldNameVariations(name));
  }

  @Test
  public void aPrefixedFieldEndsWithItsNameWithoutThePrefix() throws NoSuchFieldException {
    AttributeHelper.registerFieldPrefix("m");
    Field mName = AClassWithAPrefixedField.class.getDeclaredField("mName");
    Assert.assertEquals(Arrays.asList("mName", "Name"), AttributeHelper.getFieldNameVariations(mName));
  }

  @Test
  public void aValidatorsOwnPrefixIsStrippedUnlessTheFieldIsNamedAsIt() throws NoSuchFieldException {
    Field mName = AClassWithAPrefixedField.class.getDeclaredField("mName");
    Assert.assertEquals(Arrays.asList("mName", "Name"), variationsWithValidatorPrefix(mName, "m"));
    Assert.assertEquals(Collections.singletonList("mName"), variationsWithValidatorPrefix(mName, "mName"));
  }

  @Test
  public void aValidatorsOwnPrefixDecidesBeforeARegisteredOne() throws NoSuchFieldException {
    AttributeHelper.registerFieldPrefix("m");
    Field mName = AClassWithAPrefixedField.class.getDeclaredField("mName");
    Assert.assertEquals(Collections.singletonList("mName"), variationsWithValidatorPrefix(mName, "mName"));
  }

  private static List<String> variationsWithValidatorPrefix(Field field, String prefix) {
    ScopedConfiguration previous = new ScopedConfiguration(Collections.<RandomGenerator>emptyList(),
        Collections.singletonList(prefix), null).enter();
    try {
      return AttributeHelper.getFieldNameVariations(field);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  @Test
  public void theFieldPrefixRegistryIsDeprecated() throws NoSuchMethodException {
    Method[] registry = { AttributeHelper.class.getMethod("registerFieldPrefix", String.class),
        AttributeHelper.class.getMethod("unregisterFieldPrefix", String.class),
        AttributeHelper.class.getMethod("clearRegistry") };
    for (Method method : registry)
      Assert.assertTrue(method + " should be deprecated for ValidatorBuilder.withFieldPrefix",
          method.isAnnotationPresent(Deprecated.class));
  }

  @SuppressWarnings("unused")
  private static class AClassWithAPrefixedField {
    private String name;
    private String mName;
  }
}
