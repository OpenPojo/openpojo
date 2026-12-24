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

package com.openpojo.java17.oldasm;

import java.io.File;
import java.net.URL;

import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.utils.isolated.IsolatedOpenPojo;
import com.openpojo.validation.utils.sample.AnAbstractPerson;
import org.junit.Assert;
import org.junit.Test;
import org.objectweb.asm.ClassWriter;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Runs OpenPojo with ASM 9.0 in a class loader of its own, on classes compiled for Java 17, whose class files
 * ASM 9.0 does not read: the way a project's test classpath holds an ASM older than its class files. The subclass of
 * an abstract class is generated without reading its class file, so the classes are tested as with the ASM OpenPojo
 * is built with. Only the check of accessors by bytecode reads class files, and fails. The build copies the jar to
 * target/old-asm.
 */
public class ValidationWithAnOldASMTest {
  private static final String GETTER_TESTER = "com.openpojo.validation.test.impl.GetterTester";
  private static final String SERIALIZABLE_TESTER = "com.openpojo.validation.test.impl.SerializableTester";
  private static final String EQUALS_TESTER = "com.openpojo.validation.test.impl.EqualsAndHashCodeTester";
  private static final String OLD_ASM_JAR = "old-asm/asm-9.0.jar";

  @Test
  public void aBrokenClassFailsOnItsHashCodeWithTheOldASM() throws Exception {
    String message = failureWith(oldASM(), ABrokenCard.class, EQUALS_TESTER);

    assertThat(message, containsString("hashCode() changed with field [name], which equals() ignores"));
  }

  @Test
  public void theBrokenClassFailsOnItsHashCodeWithTheASMOpenPojoIsBuiltWith() throws Exception {
    String message = failureWith(currentASM(), ABrokenCard.class, EQUALS_TESTER);

    assertThat(message, containsString("hashCode() changed with field [name], which equals() ignores"));
  }

  @Test
  public void anAbstractClassIsTestedWithTheOldASM() throws Exception {
    Throwable failure = validateWith(oldASM(), AnAbstractShape.class, GETTER_TESTER);

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void anAbstractClassWithAGenericConstructorIsTestedWithTheOldASM() throws Exception {
    Throwable failure = validateWith(oldASM(), AnAbstractCrate.class, GETTER_TESTER);

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void aBrokenAbstractClassFailsOnItsGetterWithTheOldASM() throws Exception {
    String message = failureWith(oldASM(), ABrokenAbstractShape.class, GETTER_TESTER);

    assertThat(message, containsString("Getter returned non equal value for field=["));
    assertThat(message, containsString(ABrokenAbstractShape.class.getName()));
  }

  @Test
  public void aSerializableClassFailsOnItsFieldWithTheOldASM() throws Exception {
    String message = failureWith(oldASM(), ABrokenEnvelope.class, SERIALIZABLE_TESTER);

    assertThat(message, containsString("Class [" + ABrokenEnvelope.class.getName()
        + "] has non-serializable field type ["));
  }

  @Test
  public void theSerializableClassFailsOnItsFieldWithTheASMOpenPojoIsBuiltWith() throws Exception {
    String message = failureWith(currentASM(), ABrokenEnvelope.class, SERIALIZABLE_TESTER);

    assertThat(message, containsString("Class [" + ABrokenEnvelope.class.getName()
        + "] has non-serializable field type ["));
  }

  @Test
  public void aFieldOfASealedTypeIsTestedWithTheOldASM() throws Exception {
    Throwable failure = validateWith(oldASM(), ASealedKindHolder.class, GETTER_TESTER);

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void theFieldOfASealedTypeIsTestedWithTheASMOpenPojoIsBuiltWith() throws Exception {
    Throwable failure = validateWith(currentASM(), ASealedKindHolder.class, GETTER_TESTER);

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  @Test
  public void theCheckOfAccessorsByBytecodeFailsOnAClassTheOldASMCannotOpen() throws Exception {
    final URL[] asm = { oldASM() };
    Throwable failure = IsolatedOpenPojo.with(AnAbstractShape.class, asm, new IsolatedOpenPojo.Run<Throwable>() {
      public Throwable in(ClassLoader isolated) throws Exception {
        return IsolatedOpenPojo.validateWithAccessorsCheckedByBytecode(isolated, AnAbstractShape.class.getName(),
            GETTER_TESTER);
      }
    });

    Assert.assertNotNull("The class passed", failure);
    assertThat(failure.getClass().getName(), is(ASMReadException.class.getName()));
    assertThat(failure.getMessage(), is("Cannot read the bytecode of [" + AnAbstractShape.class.getName()
        + ".getName] to tell whether it is the getter of field [name]: Cannot open [class "
        + AnAbstractShape.class.getName() + "] with ASM [9.0]: java.lang.IllegalArgumentException: Unsupported class"
        + " file major version 61. Put an ASM 9 that reads this class file on the test classpath, or validate without"
        + " withAccessorsCheckedByBytecode()"));
  }

  @Test
  public void anAbstractClassCompiledForJava8IsTestedWithTheOldASM() throws Exception {
    Throwable failure = validateWith(oldASM(), AnAbstractPerson.class, GETTER_TESTER);

    Assert.assertNull("Expected the class to pass, got " + failure, failure);
  }

  private static String failureWith(URL asm, Class<?> pojoClass, String testerClassName) throws Exception {
    Throwable failure = validateWith(asm, pojoClass, testerClassName);
    Assert.assertTrue("Expected an AssertionError, got " + failure, failure instanceof AssertionError);
    return failure.getMessage();
  }

  private static Throwable validateWith(URL asm, final Class<?> pojoClass, final String testerClassName)
      throws Exception {
    return IsolatedOpenPojo.with(pojoClass, new URL[] { asm }, new IsolatedOpenPojo.Run<Throwable>() {
      public Throwable in(ClassLoader isolated) throws Exception {
        return IsolatedOpenPojo.validate(isolated, pojoClass.getName(), testerClassName);
      }
    });
  }

  private static URL oldASM() throws Exception {
    URL testClasses = ValidationWithAnOldASMTest.class.getProtectionDomain().getCodeSource().getLocation();
    File jar = new File(new File(testClasses.toURI()).getParentFile(), OLD_ASM_JAR);
    Assert.assertTrue("No [" + jar + "]: the build copies it there before the tests are compiled", jar.isFile());
    return jar.toURI().toURL();
  }

  private static URL currentASM() {
    return ClassWriter.class.getProtectionDomain().getCodeSource().getLocation();
  }
}
