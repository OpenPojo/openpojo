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

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.bytecode.ByteCodeFactory;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.junit.Assert;
import org.junit.Test;

/**
 * ASM 9 reads Java 17+ class files (#145), and a sealed parent is refused up front instead of failing verification.
 */
public class ByteCodeFactoryJava17Test {

  @Test
  public void subclassesAnAbstractClassCompiledForJava17() throws IOException {
    Assert.assertTrue(classFileMajorVersion(AnAbstractJava17Pojo.class) >= 61);

    Class<? extends AnAbstractJava17Pojo> subclass = ByteCodeFactory.getSubClass(AnAbstractJava17Pojo.class);
    Assert.assertNotNull(subclass);
    Assert.assertTrue(AnAbstractJava17Pojo.class.isAssignableFrom(subclass));
  }

  @Test
  public void testsGettersAndSettersOfAnAbstractJava17Pojo() {
    Validator validator = ValidatorBuilder.create()
        .with(new GetterTester())
        .with(new SetterTester())
        .build();
    validator.validate(PojoClassFactory.getPojoClass(AnAbstractJava17Pojo.class));
  }

  @Test
  public void refusesToSubclassASealedClass() {
    Assert.assertNull(ByteCodeFactory.getSubClass(ASealedAbstractPojo.class));
  }

  private static int classFileMajorVersion(Class<?> type) throws IOException {
    try (InputStream in = type.getResourceAsStream(type.getSimpleName() + ".class");
         DataInputStream data = new DataInputStream(in)) {
      data.readInt(); // magic
      data.readUnsignedShort(); // minor
      return data.readUnsignedShort();
    }
  }
}
