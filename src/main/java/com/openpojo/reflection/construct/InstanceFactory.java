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

package com.openpojo.reflection.construct;

import java.util.Arrays;
import java.util.List;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.bytecode.ByteCodeFactory;
import com.openpojo.reflection.internal.construct.ArrayLengthBasedComparator;
import com.openpojo.reflection.internal.construct.ConstructorArguments;
import com.openpojo.reflection.internal.construct.GreaterThan;
import com.openpojo.reflection.internal.construct.PermittedSubclasses;
import com.openpojo.reflection.internal.runtime.Accessibility;
import com.openpojo.reflection.internal.type.Primitives;

/**
 * This Factory has the ability to create an instance of any PojoClass.
 * This Factory can create a Pojo using exact argument list, or to randomly create an instance
 * using ANY available constructor.
 *
 * @author oshoukry
 */
public class InstanceFactory {

  /**
   * This method returns a new instance created using default constructor.
   * It is identical to calling getInstance(PojoClass, null).
   *
   * @param pojoClass
   *     The PojoClass to instantiate.
   * @return a newly created instance of the class represented in the pojoClass.
   */
  public static Object getInstance(final PojoClass pojoClass) {
    return getInstance(pojoClass, (Object[]) null);
  }

  /**
   * This method returns a new instance created using the parameters given.
   * If parameters array is null or not null but is of length zero, then the getInstance will call
   * the no arg constructor.
   * If you want to pass null to a single/multiple parameter constructor, then create an array of the correct size
   * matching the parameters.
   * Of several constructors the parameters fit, the first in the order of {@link PojoClass#getPojoConstructors()} is
   * called. A parameter fits a constructor that takes its class or a supertype of it, and a null fits any, so a String
   * goes to a constructor that takes an Object when that one is listed before the one that takes a String.
   *
   * @param pojoClass
   *     The pojoClass to instantiate.
   * @param parameters
   *     The parameters to pass to the constructor.
   * @return a newly created instance of the class represented in the pojoClass.
   */
  public static Object getInstance(final PojoClass pojoClass, final Object... parameters) {
    if (isSealedAbstractClass(pojoClass))
      throw ReflectionException.getInstance(sealedAbstractClassMessage(pojoClass.getClazz()));
    if (pojoClass.isAbstract())
      return doGetInstance(wrapAbstractClass(pojoClass), parameters);
    return doGetInstance(pojoClass, parameters);
  }

  /**
   * This method returns a new instance using the constructor with the most parameters.
   * Of several with the most, it is the first in the order of {@link PojoClass#getPojoConstructors()}.
   * The values for the constructor will come from RandomFactory.
   *
   * @param pojoClass
   *     The pojoClass to instantiate.
   * @return a newly created instance of the class represented in the pojoClass.
   */
  public static Object getMostCompleteInstance(final PojoClass pojoClass) {
    return getInstanceByCriteria(pojoClass, new GreaterThan());
  }

  /**
   * Prefers no later constructor to an earlier one, so the first of the list that can be called is the one used.
   */
  private static final ArrayLengthBasedComparator FIRST_LISTED = new ArrayLengthBasedComparator() {
    public boolean compare(final Class<?>[] leftHand, final Class<?>[] rightHand) {
      return false;
    }
  };

  /**
   * This method returns a new instance using the first constructor in the order of
   * {@link PojoClass#getPojoConstructors()}: the one with the least parameters among those that do not take the class
   * itself, and one that takes it, such as a copy constructor, only when there is no other.
   * The values for the constructor will come from RandomFactory.
   *
   * @param pojoClass
   *     The pojoClass to instantiate.
   * @return a newly created instance of the class represented in the pojoClass.
   */
  public static Object getLeastCompleteInstance(final PojoClass pojoClass) {
    return getInstanceByCriteria(pojoClass, FIRST_LISTED);
  }

  private static boolean isSealedAbstractClass(final PojoClass pojoClass) {
    return pojoClass.isAbstract() && PermittedSubclasses.areNeededFor(pojoClass.getClazz());
  }

  private static PojoClass wrapAbstractClass(final PojoClass pojoClass) {
    return PojoClassFactory.getPojoClass(ByteCodeFactory.getSubClass(pojoClass.getClazz()));
  }

  private static Object doGetInstance(PojoClass pojoClass, Object[] parameters) {
    if (!pojoClass.isConcrete()) {
      throw ReflectionException.getInstance(String.format("[%s] is not a concrete class, can't create new instance", pojoClass));
    }

    final PojoMethod constructor = getConstructorFor(pojoClass, parameters);
    if (constructor != null) {
      final Object instance = constructor.invoke(null, parameters);
      initializeBusinessKeys(pojoClass, instance);
      return instance;
    }
    throw ReflectionException.getInstance(String.format("No matching constructor for [%s] found using parameters[%s]",
        pojoClass.getClazz(), Arrays.toString(getTypes(parameters))));
  }

  /**
   * @return the first constructor the parameters fit, preferring one the JDK lets OpenPojo call; null if none fits.
   */
  private static PojoMethod getConstructorFor(final PojoClass pojoClass, final Object[] parameters) {
    final Class<?>[] parameterTypes = getTypes(parameters);
    PojoMethod refused = null;
    for (final PojoMethod constructor : pojoClass.getPojoConstructors()) {
      if (!areEquivalentParameters(upCast(constructor.getParameterTypes()), parameterTypes))
        continue;
      if (constructor.isAccessible())
        return constructor;
      if (refused == null)
        refused = constructor;
    }
    return refused;
  }

  private static void initializeBusinessKeys(PojoClass pojoClass, Object instance) {
    for (PojoField field : pojoClass.getPojoFieldsAnnotatedWith(BusinessKey.class)) {
      if (field.isFinal()) {
        // A final key keeps what its constructor assigned: writing it needs --enable-final-field-mutation (JEP 500).
        continue;
      }
      if (field.get(instance) == null || field.isPrimitive())
        field.set(instance, RandomFactory.getRandomValue(field));
    }
  }

  /**
   * This method will upCast Native parameters to their equivalent Class-es.
   *
   * @param parameterTypes
   *     The array of parameters needed to be upCast.
   * @return An upcasted array of parameters (i.e. short -> Short, int -> Int, String doesn't change).
   */
  private static Class<?>[] upCast(final Class<?>[] parameterTypes) {
    final Class<?>[] upCastedParameters = new Class[parameterTypes.length];

    for (int idx = 0; idx < parameterTypes.length; idx++)
      upCastedParameters[idx] = Primitives.getInstance().autoBox(parameterTypes[idx]);

    return upCastedParameters;
  }


  /**
   * This method evaluates if the parameters are equivalent / compatible.
   * Null values in the givenTypes are treated as compatible.
   *
   * @param expectedTypes
   *     The expected types.
   * @param givenTypes
   *     The given types to compare with.
   * @return True if the given can be used as argument list for expected.
   */
  private static boolean areEquivalentParameters(final Class<?>[] expectedTypes, final Class<?>[] givenTypes) {
    if (expectedTypes.length == 0) {
      return givenTypes.length == 0;
    }

    if (givenTypes.length != expectedTypes.length) {
      return false;
    }

    for (int idx = 0; idx < expectedTypes.length; idx++) {
      if (!isAssignableFrom(expectedTypes[idx], givenTypes[idx])) {
        return false;
      }
    }
    return true;
  }

  private static boolean isAssignableFrom(final Class<?> expectedType, final Class<?> givenType) {
    return givenType == null || expectedType.isAssignableFrom(givenType);
  }

  private static Class<?>[] getTypes(final Object... parameters) {

    if (parameters == null || parameters.length == 0) {
      return new Class<?>[0];
    }

    final Class<?>[] types = new Class<?>[parameters.length];
    for (int i = 0; i < parameters.length; i++) {
      if (parameters[i] != null) {
        types[i] = parameters[i].getClass();
      }
    }
    return types;
  }

  /**
   * An abstract class is built through its generated subclass, which is looked up once for both choosing the
   * constructor and calling it. A sealed abstract class is built as one of its permitted subclasses, by the same
   * criteria.
   */
  private static Object getInstanceByCriteria(final PojoClass pojoClass, final ArrayLengthBasedComparator comparator) {
    if (isSealedAbstractClass(pojoClass)) {
      return PermittedSubclasses.makeOne(pojoClass.getClazz(), new PermittedSubclasses.Maker() {
        public Object make(Class<?> permittedSubclass) {
          return getInstanceByCriteria(PojoClassFactory.getPojoClass(permittedSubclass), comparator);
        }
      });
    }
    final PojoClass subClass = pojoClass.isAbstract() ? wrapAbstractClass(pojoClass) : null;
    final PojoMethod constructor = getConstructorByCriteria(pojoClass, subClass, comparator);
    final Object[] parameters = ConstructorArguments.random(pojoClass, constructor);
    return doGetInstance(subClass != null ? subClass : pojoClass, parameters);
  }

  private static PojoMethod getConstructorByCriteria(final PojoClass pojoClass, final PojoClass subClass,
                                                     final ArrayLengthBasedComparator comparator) {
    PojoMethod constructor = null;
    boolean anyRefused = false;
    final List<PojoMethod> subClassConstructors = subClass != null ? subClass.getPojoConstructors() : null;
    for (final PojoMethod pojoConstructor : pojoClass.getPojoConstructors()) {
      if (pojoConstructor.isSynthetic() || (pojoClass.isAbstract() && pojoConstructor.isPrivate()))
        continue;
      if (!isReachable(pojoConstructor, subClassConstructors)) {
        anyRefused = true;
        continue;
      }
      if (constructor == null
          || comparator.compare(pojoConstructor.getParameterTypes(), constructor.getParameterTypes()))
        constructor = pojoConstructor;
    }
    if (constructor == null && anyRefused)
      throw ReflectionException.getInstance(noReachableConstructorMessage(pojoClass.getClazz()));
    return constructor;
  }

  /**
   * A constructor the JDK will not let OpenPojo call, such as a private one in a package its module does not open,
   * is passed over for one it can call. An abstract class is built through its generated subclass, which declares only
   * the parent constructors it can call: in a child class loader, as for every java.* class, only the public and
   * protected ones.
   *
   * @param subClassConstructors the constructors of the generated subclass, or null for a concrete class.
   */
  private static boolean isReachable(final PojoMethod pojoConstructor, final List<PojoMethod> subClassConstructors) {
    if (subClassConstructors == null)
      return pojoConstructor.isAccessible();
    for (final PojoMethod subClassConstructor : subClassConstructors)
      if (Arrays.equals(subClassConstructor.getParameterTypes(), pojoConstructor.getParameterTypes()))
        return true;
    return false;
  }

  private static String sealedAbstractClassMessage(final Class<?> type) {
    return "OpenPojo cannot call a constructor of [" + type.getName() + "] directly: it is sealed, so OpenPojo makes"
        + " it from one of its permitted subclasses, whose constructors are their own. Test those subclasses instead,"
        + " and leave abstract classes out of validation with FilterNonConcrete; in your own code, use"
        + " getLeastCompleteInstance or getMostCompleteInstance.";
  }

  private static String noReachableConstructorMessage(final Class<?> type) {
    String message = "OpenPojo cannot make a [" + type.getName() + "]: the JDK does not let it call any of its"
        + " constructors. Register a RandomGenerator for [" + type.getName() + "] with"
        + " RandomFactory.addRandomGenerator(..)";
    final String flag = Accessibility.addOpensFlag(type);
    return message + (flag == null ? "." : ", or start the test JVM with [" + flag + "].");
  }

  private InstanceFactory() {
    throw new UnsupportedOperationException(InstanceFactory.class.getName() +  " should not be constructed!");
  }
}
