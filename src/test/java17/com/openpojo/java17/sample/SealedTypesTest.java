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

package com.openpojo.java17.sample;

import java.util.HashSet;
import java.util.Set;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * A sealed class or interface is made from one of its permitted subclasses, chosen at random; a sealed type that
 * cannot be made fails with a message naming it instead of a NullPointerException.
 */
public class SealedTypesTest {

  @Test
  public void instanceFactoryMakesASealedAbstractClassFromAPermittedSubclass() {
    Object instance = InstanceFactory.getLeastCompleteInstance(PojoClassFactory.getPojoClass(ASealedAbstractPojo.class));
    Assert.assertTrue(String.valueOf(instance), instance instanceof APermittedPojo);
  }

  @Test
  public void getterAndSetterTesterPassOnASealedAbstractClass() {
    Validator validator = ValidatorBuilder.create()
        .with(new GetterTester())
        .with(new SetterTester())
        .build();
    validator.validate(PojoClassFactory.getPojoClass(ASealedAbstractPojo.class));
  }

  @Test
  public void randomFactoryMakesASealedInterfaceFromARandomPermittedSubclass() {
    Set<Class<?>> seen = new HashSet<Class<?>>();
    for (int attempt = 0; attempt < 200; attempt++) {
      Object value = RandomFactory.getRandomValue(ASealedShape.class);
      Assert.assertTrue(String.valueOf(value), value instanceof ASealedShape);
      seen.add(value.getClass());
    }
    Assert.assertTrue(String.valueOf(seen), seen.contains(ACircle.class));
    Assert.assertTrue(String.valueOf(seen), seen.contains(ASquare.class));
  }

  @Test
  public void randomFactoryMakesARecordWithASealedInterfaceComponent() {
    Object record = RandomFactory.getRandomValue(ARecordWithASealedComponent.class);
    Assert.assertTrue(String.valueOf(record), record instanceof ARecordWithASealedComponent);
    Assert.assertTrue(String.valueOf(record), ((ARecordWithASealedComponent) record).shape() instanceof ASealedShape);
  }

  @Test
  public void validatorMakesABeanWithASealedAbstractField() {
    Validator validator = ValidatorBuilder.create()
        .with(new GetterTester())
        .with(new SetterTester())
        .build();
    validator.validate(PojoClassFactory.getPojoClass(ABeanWithASealedField.class));
  }

  @Test
  public void sealedClassThatCannotBeMadeFailsWithAClearMessageNamingIt() {
    try {
      InstanceFactory.getInstance(PojoClassFactory.getPojoClass(ASealedWithoutInstance.class));
      Assert.fail("A sealed class with no concrete permitted subclass was made");
    } catch (ReflectionException expected) {
      Assert.assertTrue(String.valueOf(expected.getMessage()),
          expected.getMessage().contains(ASealedWithoutInstance.class.getName()));
    }
  }
}
