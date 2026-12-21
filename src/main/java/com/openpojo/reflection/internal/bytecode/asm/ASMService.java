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

package com.openpojo.reflection.internal.bytecode.asm;

import java.util.HashMap;
import java.util.Map;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.exception.ReflectionException;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;

public class ASMService {
  private static final ClassValue<Map<String, Class<?>>> GENERATED_SUB_CLASSES = new ClassValue<Map<String, Class<?>>>() {
    @Override
    protected Map<String, Class<?>> computeValue(Class<?> parentClass) {
      return new HashMap<String, Class<?>>();
    }
  };
  private Logger logger = LoggerFactory.getLogger(this.getClass());

  private ASMService() {
  }

  public static ASMService getInstance() {
    return Instance.INSTANCE;
  }

  public <T> Class<? extends T> createSubclassFor(Class<T> clazz) {
    SubClassDefinition subClassDefinition = new DefaultSubClassDefinition(clazz);
    return createSubclassFor(clazz, subClassDefinition);
  }

  /**
   * Generates a subclass of a class, once per class and name: two classes of the same name, defined by two loaders,
   * each get their own.
   *
   * @throws ReflectionException when no subclass can extend the class, saying why and what to do instead.
   */
  @SuppressWarnings("unchecked")
  public <T> Class<? extends T> createSubclassFor(Class<T> clazz, SubClassDefinition subClassDefinition) {
    Map<String, Class<?>> generatedForClass = GENERATED_SUB_CLASSES.get(clazz);
    synchronized (generatedForClass) {
      Class<?> generatedClass = generatedForClass.get(subClassDefinition.getGeneratedClassName());
      if (generatedClass != null) {
        logger.info("Reusing already generated sub-class for class [{0}]", clazz.getName());
      } else {
        generatedClass = generate(clazz, subClassDefinition);
        generatedForClass.put(subClassDefinition.getGeneratedClassName(), generatedClass);
      }
      return (Class<? extends T>) generatedClass;
    }
  }

  private Class<?> generate(Class<?> clazz, SubClassDefinition subClassDefinition) {
    SubClassDefiner definer = SubClassDefiner.forParent(clazz, subClassDefinition.getGeneratedClassName());
    SubClassPlan plan = SubClassPlan.of(clazz, definer);
    try {
      return definer.define(subClassDefinition.getGeneratedClassName(), getSubClassByteCode(subClassDefinition, plan));
    } catch (Throwable throwable) {
      throw ReflectionException.getInstance("Failed to create subclass for class: " + clazz, throwable);
    }
  }

  private byte[] getSubClassByteCode(SubClassDefinition subClassDefinition, SubClassPlan plan) {

    ClassReader classReader = subClassDefinition.getClassReader();
    ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);

    classReader.accept(new SubClassCreator(cw, subClassDefinition.getGeneratedClassNameAsJDKPath(), plan), 0);

    cw.visitEnd();
    return cw.toByteArray();
  }

  private static class Instance {
    private static final ASMService INSTANCE = new ASMService();
  }
}
