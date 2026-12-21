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

package com.openpojo.issues.issue84;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.bytecode.asm.SimpleClassLoader;
import com.openpojo.reflection.java.load.ClassUtil;
import com.openpojo.utils.jdk.JdkEncapsulation;
import com.openpojo.validation.Validator;
import com.openpojo.validation.ValidatorBuilder;
import com.openpojo.validation.test.impl.GetterTester;
import com.openpojo.validation.test.impl.SetterTester;
import org.hamcrest.CoreMatchers;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class IssueTest {
  private static final String KRB5_ADD_OPENS = "--add-opens java.security.jgss/sun.security.krb5";
  private Class<?> classWithCredentialsDumperClass;
  private Class<?> credentialsClass;

  @Before
  public void setup() throws Exception {
    credentialsClass = ClassUtil.loadClass("sun.security.krb5.Credentials");
    Assume.assumeTrue(credentialsClass != null);
    classWithCredentialsDumperClass = getClassWithCredentialsDumperClass();
  }

  private Class<?> getClassWithCredentialsDumperClass() throws Exception {
    return new SimpleClassLoader().loadThisClass(ClassWithCredentialsDumper.dump(), "com.openpojo.issues.issue84.ClassWithCredentials");
  }

  /**
   * From JDK 16 the JDK does not open sun.security.krb5 unless asked, and OpenPojo must say how to open it.
   */
  private boolean refusedOnThisJdk() {
    return !JdkEncapsulation.isOpen(credentialsClass);
  }

  @Test
  public void end2endTest() {
    final PojoClass pojoClass = PojoClassFactory.getPojoClass(classWithCredentialsDumperClass);
    final Validator validator = ValidatorBuilder.create()
        .with(new GetterTester())
        .with(new SetterTester())
        .build();
    if (refusedOnThisJdk()) {
      JdkEncapsulation.assertRefusedNaming(KRB5_ADD_OPENS, new Runnable() {
        public void run() {
          validator.validate(pojoClass);
        }
      });
      return;
    }
    validator.validate(pojoClass);
  }

  @Test
  public void canGenerateCredentials() {
    if (refusedOnThisJdk()) {
      JdkEncapsulation.assertRefusedNaming(KRB5_ADD_OPENS, new Runnable() {
        public void run() {
          RandomFactory.getRandomValue(credentialsClass);
        }
      });
      return;
    }
    Object credentials = RandomFactory.getRandomValue(credentialsClass);
    Assert.assertThat(credentials, CoreMatchers.notNullValue());
  }

}