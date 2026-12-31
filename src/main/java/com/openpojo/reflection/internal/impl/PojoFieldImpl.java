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

package com.openpojo.reflection.internal.impl;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.reflection.internal.runtime.JavaTypes;
import com.openpojo.reflection.internal.type.Resolver;
import com.openpojo.reflection.internal.utils.ToStringHelper;

/**
 * This is the default implementation for PojoField Interface.
 * This is an immutable object and is not supposed to be created directly.
 * see {@link PojoClassFactory}
 *
 * @author oshoukry
 */
class PojoFieldImpl implements PojoField {

  private static final AtomicBoolean FINAL_FIELD_WRITE_REPORTED = new AtomicBoolean();

  private final Field field;
  private final boolean accessible;
  private final PojoMethod fieldGetter;
  private final PojoMethod fieldSetter;

  PojoFieldImpl(final Field field) {
    this.field = field;
    this.accessible = Accessibility.trySetAccessible(field);
    fieldGetter = PojoMethodFactory.getFieldGetter(field);
    fieldSetter = PojoMethodFactory.getFieldSetter(field);
  }

  public boolean isAccessible() {
    return accessible;
  }

  private void ensureAccessible() {
    if (!accessible)
      throw ReflectionException.getInstance(Accessibility.inaccessibleMessage(field));
  }

  public Object get(final Object instance) {
    ensureAccessible();
    try {
      return field.get(instance);
    } catch (IllegalArgumentException e) {
      throw ReflectionException.getInstance(e.getMessage(), e);
    } catch (IllegalAccessException e) {
      throw ReflectionException.getInstance(e.getMessage(), e);
    } catch (NullPointerException e) {
      throw ReflectionException.getInstance(e.getMessage(), e);
    }
  }

  public String getName() {
    return field.getName();
  }

  public void set(final Object instance, final Object value) {
    ensureAccessible();
    if (isFinal() && !isStatic())
      reportFirstFinalFieldWrite();
    try {
      field.set(instance, value);
    } catch (IllegalArgumentException e) {
      throw ReflectionException.getInstance(e.getMessage(), e);
    } catch (IllegalAccessException e) {
      if (isFinal())
        throw ReflectionException.getInstance(Accessibility.finalFieldWriteMessage(field), e);
      throw ReflectionException.getInstance(e.getMessage(), e);
    } catch (NullPointerException e) {
      throw ReflectionException.getInstance(e.getMessage(), e);
    }
  }

  private void reportFirstFinalFieldWrite() {
    if (!JavaTypes.isRecord(field.getDeclaringClass()) && FINAL_FIELD_WRITE_REPORTED.compareAndSet(false, true))
      LoggerFactory.getLogger(PojoField.class).warn("Writing final field [{0}] through reflection. JDK 26 warns about"
          + " this and a later JDK denies it (JEP 500); set final fields through the constructor instead. Reported once"
          + " per JVM.", field);
  }

  public boolean hasGetter() {
    return fieldGetter != null;
  }

  public PojoMethod getGetter() {
    return fieldGetter;
  }

  public Object invokeGetter(final Object instance) {
    try {
      return fieldGetter.invoke(instance, (Object[]) null);
    } catch (NullPointerException e) {
      String message = "Null pointer exception invoking [" + fieldGetter + "] on instance [" + instance + "]";
      throw ReflectionException.getInstance(message, e);
    }

  }

  public boolean hasSetter() {
    return fieldSetter != null;
  }

  public PojoMethod getSetter() {
    return fieldSetter;
  }

  public PojoClass getDeclaringPojoClass() {
    return PojoClassFactory.getPojoClass(field.getDeclaringClass());
  }

  public void invokeSetter(final Object instance, final Object value) {
    try {
      fieldSetter.invoke(instance, value);
    } catch (NullPointerException e) {
      String message = "Null pointer exception invoking [" + fieldSetter + "] on instance [" + instance + "] with value [" +
          value + "]";
      throw ReflectionException.getInstance(message, e);
    }
  }

  public Class<?> getType() {
    return field.getType();
  }

  public boolean isParameterized() {
    Type type = field.getGenericType();
    return type instanceof ParameterizedType;
  }

  public List<Type> getParameterTypes() {
    List<Type> genericTypes = new LinkedList<Type>();
    if (isParameterized())
      Collections.addAll(genericTypes, Resolver.getParameterTypes(field.getGenericType()));
    else
      if (isArray())
        Collections.addAll(genericTypes, getType().getComponentType());
    return genericTypes;
  }

  public <T extends Annotation> T getAnnotation(final Class<T> annotationClass) {
    return field.getAnnotation(annotationClass);
  }

  public List<? extends Annotation> getAnnotations() {
    return Arrays.asList(field.getAnnotations());
  }

  public boolean isPrimitive() {
    return getType().isPrimitive();
  }

  public boolean isFinal() {
    return Modifier.isFinal(field.getModifiers());
  }

  public boolean isStatic() {
    return Modifier.isStatic(field.getModifiers());
  }

  public boolean isPrivate() {
    return Modifier.isPrivate(field.getModifiers());
  }

  public boolean isPackagePrivate() {
    int modifiers = field.getModifiers();
    return (Modifier.PRIVATE & modifiers
        | Modifier.PROTECTED & modifiers
        | Modifier.PUBLIC & modifiers) == 0;
  }

  public boolean isProtected() {
    return Modifier.isProtected(field.getModifiers());
  }

  public boolean isPublic() {
    return Modifier.isPublic(field.getModifiers());
  }

  public boolean isTransient() {
    return Modifier.isTransient(field.getModifiers());
  }

  public boolean isVolatile() {
    return Modifier.isVolatile(field.getModifiers());
  }

  public boolean isSynthetic() {
    return field.isSynthetic();
  }

  public boolean isArray() {
    return field.getType().isArray();
  }

  @Override
  public String toString() {
    return String.format("PojoFieldImpl [field=%s, fieldGetter=%s, fieldSetter=%s]", field, fieldGetter, fieldSetter);
  }

  public String toString(final Object instance) {
    final Object value = get(instance);
    // Expanding each constant would print every static field again for every constant.
    if (isStatic() && field.getDeclaringClass().isInstance(value))
      return ToStringHelper.nameValuePair(getName(), ToStringHelper.shortForm(value));
    return ToStringHelper.nameValuePair(getName(), value);
  }
}
