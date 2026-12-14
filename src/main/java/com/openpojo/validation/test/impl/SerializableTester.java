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

package com.openpojo.validation.test.impl;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.NotSerializableException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.bytecode.asm.ASMNotLoadedException;
import com.openpojo.validation.affirm.Affirm;
import com.openpojo.validation.test.Tester;
import com.openpojo.validation.utils.CloseableHelper;
import com.openpojo.validation.utils.ValidationHelper;

/**
 * This tester ensures that you are able to serialize and deserialize objects without any errors.
 *
 * If used with StrictValidation, the SerializableTester will fail if a member variable is an interface
 * and the interface doesn't explicitly extend Serializable.
 *
 * @author oshoukry
 */
public class SerializableTester implements Tester {
  private static final ClassLoader PLATFORM_CLASS_LOADER = ClassLoader.getSystemClassLoader().getParent();
  private final Logger logger = LoggerFactory.getLogger(SerializableTester.class);
  private final boolean useStrictValidation;

  public SerializableTester() {
    this(false);
  }

  public SerializableTester(boolean useStrictValidation) {
    this.useStrictValidation = useStrictValidation;
  }

  public void run(PojoClass pojoClass) {
    final Class<?> clazz = pojoClass.getClazz();

    if (Serializable.class.isAssignableFrom(clazz)) {
      Object instance = RandomFactory.getRandomValue(clazz);
      boolean finalFieldsLeftNull = ensureNoFieldsAreNull(pojoClass, instance);
      verifyRoundTrip(pojoClass, instance);

      if (finalFieldsLeftNull) {
        // Final fields are never written, so give them values through the constructor with the most arguments.
        Object mostCompleteInstance = getMostCompleteInstance(pojoClass);
        if (mostCompleteInstance != null) {
          ensureNoFieldsAreNull(pojoClass, mostCompleteInstance);
          verifyRoundTrip(pojoClass, mostCompleteInstance);
        }
      }
    } else {
      logger.warn("Class [" + clazz + "] is not serializable, skipping validation");
    }
  }

  private void verifyRoundTrip(PojoClass pojoClass, Object instance) {
    try {
      byte[] serializedObject = serialize(pojoClass, instance);
      Object instance2 = deSerialize(serializedObject, instance.getClass());
      Affirm.affirmNotNull(SeededMessage.of("Failed to load serialized object [" + instance + "]"), instance2);
    } catch (Exception e) {
      Affirm.fail(SeededMessage.of("Failed to run " + this.getClass().getName() + " - Got exception [" + e
          + "] on PojoClass " + pojoClass));
    }
  }

  private Object getMostCompleteInstance(PojoClass pojoClass) {
    try {
      return ValidationHelper.getMostCompleteInstance(pojoClass);
    } catch (RuntimeException e) {
      if (ASMNotLoadedException.findIn(e) != null)
        throw e;
      logger.warn("Could not construct [" + pojoClass.getClazz() + "] with its most complete constructor, final fields left "
          + "null were not checked for serialization [" + e + "]");
      return null;
    }
  }

  /**
   * Fills every null non-final instance field with a random value, in the class and its superclasses up to the first
   * JDK class. A JDK superclass, such as RuntimeException, ArrayList or Date, serializes its own state, and from JDK 16
   * its fields cannot be read without --add-opens. Static fields belong to no instance and are left alone.
   *
   * @return true if a final instance field was left null, since final fields are never written.
   */
  private boolean ensureNoFieldsAreNull(PojoClass pojoClass, Object instance) {
    boolean finalFieldsLeftNull = false;
    PojoClass currentPojo = pojoClass;
    while (currentPojo != null && !isJdkClass(currentPojo.getClazz())) {
      for (PojoField field : currentPojo.getPojoFields()) {
        if (field.isStatic())
          continue;
        PojoClass fieldClass = PojoClassFactory.getPojoClass(field.getType());
        if (useStrictValidation && !fieldClass.extendz(Serializable.class) && fieldClass.isInterface() && !field.isTransient()) {
          Affirm.fail("Field ["
                  + field.getName()
                  + "] is an interface that allows non-Serializable types on a Serializable ["
                  + pojoClass.getClazz()
                  + "]"
              );
        }
        if (field.get(instance) == null) {
          if (!field.isFinal())
            field.set(instance, RandomFactory.getRandomValue(field));
          else
            finalFieldsLeftNull = true;
        }
      }
      currentPojo = currentPojo.getSuperClass();
    }
    return finalFieldsLeftNull;
  }

  /**
   * @return true for a class the JVM's boot or platform class loader loaded, which is how the JDK's own classes load.
   */
  private static boolean isJdkClass(Class<?> clazz) {
    final ClassLoader loader = clazz.getClassLoader();
    return loader == null || loader == PLATFORM_CLASS_LOADER;
  }

  private byte[] serialize(PojoClass pojoClass, Object object) {
    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    ObjectOutputStream objectOutputStream = null;

    try {
      logger.debug("Serializing [" + object + "] to byte[]");
      objectOutputStream = new ObjectOutputStream(outputStream);
      objectOutputStream.writeObject(object);
    } catch (NotSerializableException notSerializable) {
      final String failMessage = getFailMessage(pojoClass, notSerializable);
      Affirm.fail(SeededMessage.of(failMessage));
    } catch (IOException e) {
      throw new RuntimeException(e);
    } finally {
      CloseableHelper.closeResources(objectOutputStream, outputStream);
    }
    return outputStream.toByteArray();
  }

  private String getFailMessage(PojoClass pojoClass, NotSerializableException notSerializable) {
    String message = "Class [" + pojoClass.getClazz().getName() + "] has non-serializable field type [";
    boolean found = false;
    for (PojoField field : pojoClass.getPojoFields())
      if (field.getType().getName().equals(notSerializable.getMessage())) {
        found = true;
        message += field;
      }
    if (!found)
      message += notSerializable.getMessage() + "] which is inherited from a super class";
    else
      message += "]";
    return message;
  }

  private <T> T deSerialize(byte[] bytes, Class<T> clazz) {

    final T outClazz;
    logger.debug("De-Serializing [" + clazz.getName() + "] from byte[]");
    ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes);
    ObjectInputStream objectInputStream = null;

    try {
      objectInputStream = new ObjectInputStream(inputStream);
      outClazz = clazz.cast(objectInputStream.readObject());
    } catch (Exception e) {
      throw new RuntimeException(e);
    } finally {
      CloseableHelper.closeResources(objectInputStream, inputStream);
    }
    return outClazz;
  }

}
