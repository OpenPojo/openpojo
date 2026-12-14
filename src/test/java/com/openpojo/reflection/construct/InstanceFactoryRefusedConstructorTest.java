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

package com.openpojo.reflection.construct;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.PojoParameter;
import com.openpojo.reflection.construct.sampleclasses.AClassMadeByOneOfItsConstructors;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

/**
 * A constructor the JDK refuses to open is neither chosen nor called. The refusal is simulated, so this runs on every
 * JDK and whatever the build opens.
 */
public class InstanceFactoryRefusedConstructorTest {

  @Test
  public void theMostCompleteInstanceComesFromAConstructorItCanCall() {
    final PojoClass pojoClass = aClassWhoseConstructorIsRefused("(String, String)");
    assertThat(madeBy(InstanceFactory.getMostCompleteInstance(pojoClass)), not(is("(String, String)")));
  }

  @Test
  public void aRefusedConstructorThatAlsoFitsTheArgumentsIsNotCalled() {
    final PojoClass pojoClass = aClassWhoseConstructorIsRefused("(Object)");
    assertThat(madeBy(InstanceFactory.getLeastCompleteInstance(pojoClass)), is("(String)"));
  }

  @Test
  public void whenEveryConstructorIsRefusedItAsksForAGenerator() {
    final PojoClass pojoClass = aClassWhoseConstructorIsRefused("(Object)", "(String)", "(String, String)");
    try {
      InstanceFactory.getMostCompleteInstance(pojoClass);
    } catch (final ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("[" + AClassMadeByOneOfItsConstructors.class.getName() + "]"));
      assertThat(expected.getMessage(), containsString("RandomFactory.addRandomGenerator"));
      return;
    }
    fail("every constructor is refused, yet an instance was made");
  }

  @Test
  public void whenOnlyARefusedConstructorFitsItsRefusalIsReported() {
    final PojoClass pojoClass = aClassWhoseConstructorIsRefused("(String, String)");
    try {
      InstanceFactory.getInstance(pojoClass, "first", "second");
    } catch (final ReflectionException expected) {
      assertThat(expected.getMessage(), containsString("the JDK refused"));
      return;
    }
    fail("only a refused constructor fits, yet an instance was made");
  }

  private static String madeBy(final Object instance) {
    return ((AClassMadeByOneOfItsConstructors) instance).getMadeBy();
  }

  /**
   * @return the sample class with its constructors in a fixed order, the refused ones first.
   */
  private static PojoClass aClassWhoseConstructorIsRefused(final String... refusedSignatures) {
    final List<String> refused = Arrays.asList(refusedSignatures);
    final PojoClass real = PojoClassFactory.getPojoClass(AClassMadeByOneOfItsConstructors.class);
    final List<PojoMethod> constructors = new ArrayList<PojoMethod>();
    for (final PojoMethod constructor : real.getPojoConstructors())
      if (refused.contains(signatureOf(constructor)))
        constructors.add(0, new AConstructor(constructor, true));
      else
        constructors.add(new AConstructor(constructor, false));
    return (PojoClass) Proxy.newProxyInstance(InstanceFactoryRefusedConstructorTest.class.getClassLoader(),
        new Class<?>[] { PojoClass.class }, new InvocationHandler() {
          public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getName().equals("getPojoConstructors"))
              return constructors;
            if (method.getName().equals("getPojoFieldsAnnotatedWith"))
              return Collections.emptyList();
            return method.invoke(real, args);
          }
        });
  }

  private static String signatureOf(final PojoMethod constructor) {
    final StringBuilder signature = new StringBuilder("(");
    for (final Class<?> type : constructor.getParameterTypes())
      signature.append(signature.length() > 1 ? ", " : "").append(type.getSimpleName());
    return signature.append(")").toString();
  }

  /**
   * A real constructor that, when refused, behaves as one the JDK will not open.
   */
  private static final class AConstructor implements PojoMethod {
    private final PojoMethod real;
    private final boolean refused;

    AConstructor(final PojoMethod real, final boolean refused) {
      this.real = real;
      this.refused = refused;
    }

    private Object refuse() {
      throw ReflectionException.getInstance("the JDK refused " + real);
    }

    public Object invoke(Object instance, Object... parameters) {
      return refused ? refuse() : real.invoke(instance, parameters);
    }

    public List<PojoParameter> getPojoParameters() {
      return real.getPojoParameters();
    }

    public Class<?>[] getParameterTypes() {
      return real.getParameterTypes();
    }

    public Type[] getGenericParameterTypes() {
      return real.getGenericParameterTypes();
    }

    public boolean isFinal() {
      return real.isFinal();
    }

    public boolean isSynthetic() {
      return real.isSynthetic();
    }

    public boolean isStatic() {
      return real.isStatic();
    }

    public boolean isConstructor() {
      return real.isConstructor();
    }

    public boolean isAbstract() {
      return real.isAbstract();
    }

    public Class<?> getReturnType() {
      return real.getReturnType();
    }

    public boolean isPrivate() {
      return real.isPrivate();
    }

    public boolean isProtected() {
      return real.isProtected();
    }

    public boolean isPublic() {
      return real.isPublic();
    }

    public boolean isPackagePrivate() {
      return real.isPackagePrivate();
    }

    public String getName() {
      return real.getName();
    }

    public List<? extends Annotation> getAnnotations() {
      return real.getAnnotations();
    }

    public <T extends Annotation> T getAnnotation(Class<T> annotationClass) {
      return real.getAnnotation(annotationClass);
    }

    public boolean isAccessible() {
      return !refused;
    }

    public String toString() {
      return (refused ? "refused " : "") + real;
    }
  }
}
