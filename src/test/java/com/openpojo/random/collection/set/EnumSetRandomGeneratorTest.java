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

package com.openpojo.random.collection.set;

import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import com.openpojo.random.ParameterizableRandomGenerator;
import com.openpojo.random.collection.support.EnumType;
import com.openpojo.random.collection.util.BaseCollectionRandomGeneratorTest;
import com.openpojo.random.internal.util.SomeEnum;
import com.openpojo.reflection.Parameterizable;
import com.openpojo.reflection.java.load.ClassUtil;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class EnumSetRandomGeneratorTest extends BaseCollectionRandomGeneratorTest {

  @Override
  protected ParameterizableRandomGenerator getInstance() {
    return EnumSetRandomGenerator.getInstance();
  }

  @Override
  protected Class<? extends ParameterizableRandomGenerator> getGeneratorClass() {
    return EnumSetRandomGenerator.class;
  }

  @Override
  protected Class<? extends Collection> getExpectedTypeClass() {
    return EnumSet.class;
  }

  @Override
  @SuppressWarnings("unchecked")
  protected Class<? extends Collection> getGeneratedTypeClass() {
    return (Class<? extends Collection>) ClassUtil.loadClass("java.util.RegularEnumSet");
  }

  @Override
  protected Class<?> getDefaultType() {
    return SomeEnum.class;
  }

  @Override
  protected Class<?> getGenericType() {
    return EnumType.class;
  }

  public static class BoundedEnum<E extends Enum<E>> {
  }

  @Test
  @SuppressWarnings({ "rawtypes", "unchecked" })
  public void fallsBackToABasicEnumSetWhenTheElementTypeResolvesToANonEnum() {
    final Type enumBound = BoundedEnum.class.getTypeParameters()[0];
    Parameterizable parameterizable = new Parameterizable() {
      public Class<?> getType() {
        return EnumSet.class;
      }

      public boolean isParameterized() {
        return true;
      }

      public List<Type> getParameterTypes() {
        return Collections.singletonList(enumBound);
      }
    };

    Collection generated = EnumSetRandomGenerator.getInstance().doGenerate(parameterizable);
    Assert.assertTrue(generated instanceof EnumSet);
    Assert.assertFalse(generated.isEmpty());
  }
}
