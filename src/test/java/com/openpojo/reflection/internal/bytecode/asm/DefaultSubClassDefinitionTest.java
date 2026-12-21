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

package com.openpojo.reflection.internal.bytecode.asm;

import java.util.AbstractList;
import javax.net.SocketFactory;

import com.openpojo.reflection.internal.bytecode.asm.sample.inheritance.AnAbstractNamed;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

public class DefaultSubClassDefinitionTest {

  @Test
  public void theSubclassOfAJavaClassIsNamedOutsideJava() {
    assertThat(DefaultSubClassDefinition.generatedClassNameFor(AbstractList.class),
        is("com.openpojo.generated.java.util.AbstractList__Generated_OpenPojo"));
  }

  @Test
  public void theSubclassOfAJavaxClassKeepsItsPackage() {
    assertThat(DefaultSubClassDefinition.generatedClassNameFor(SocketFactory.class),
        is("javax.net.SocketFactory__Generated_OpenPojo"));
  }

  @Test
  public void theSubclassOfAnyOtherClassKeepsItsPackage() {
    assertThat(DefaultSubClassDefinition.generatedClassNameFor(AnAbstractNamed.class),
        is(AnAbstractNamed.class.getName() + SubClassDefinition.GENERATED_CLASS_POSTFIX));
  }

  @Test
  public void aRefusalForAJavaClassSaysOnlyTheJdkMayDefineClassesThere() {
    final SubClassDefiner definer = SubClassDefiner.forParent(AbstractList.class,
        DefaultSubClassDefinition.generatedClassNameFor(AbstractList.class));
    assertThat(definer.whyOutsideParentPackage(), is("only the JDK may define classes in java.* packages"));
  }

  @Test
  public void theDefinitionUsesThatName() {
    assertThat(new DefaultSubClassDefinition(AbstractList.class).getGeneratedClassName(),
        is("com.openpojo.generated.java.util.AbstractList__Generated_OpenPojo"));
  }
}
