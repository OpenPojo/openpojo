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

package com.openpojo.validation;

import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;

/**
 * This Validator interface defines how PojoValidation is handled.
 *
 * @author oshoukry
 */
public interface Validator {

  /**
   * Validate for a given pojoClass. The run fails when the class is skipped: a synthetic class, or an interface, an
   * enum or the class of an enum constant that has a body when the validator has testers and no rules.
   *
   * @param pojoClass
   *     the PojoClass to validate.
   */
  void validate(PojoClass pojoClass);

  /**
   * Validate for a given list of pojo classes. The run fails when it validates none: an empty list, or only classes
   * that are skipped, as a synthetic class is.
   *
   * @param pojoClasses
   *     the set of PojoClasses to validate.
   */
  void validate(List<PojoClass> pojoClasses);

  /**
   * Validate for a given package and a filter. The run fails when the package and the filters select no class, as
   * with a package that holds only sub-packages or a filter that keeps nothing, and when it validates none of the
   * classes selected, as with a package that holds only a package-info.
   * <br>
   * It also fails, before any class is validated, when the package holds a class that cannot be loaded, as when its
   * superclass or the type of one of its fields is missing at run time: every such class is named, with what the JVM
   * says of it, whatever the filters. A list from {@code PojoClassFactory.getPojoClasses} is without such a class, so
   * a run over that list does not fail for it.
   *
   * @param packageName
   *     The package name to run the validation against.
   * @param filters
   *     The filter(s) to be used for filtering which classes are to be included in the validation.
   *
   * @return the list of PojoClasses selected, any that were skipped included.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when the package holds a class that cannot be loaded.
   */
  List<PojoClass> validate(String packageName, PojoClassFilter... filters);

  /**
   * Validate for a given package and all its sub-packages with a given filter. The run fails when the packages and
   * the filters select no class, and when it validates none of the classes selected. It also fails, before any class
   * is validated, when one of the packages holds a class that cannot be loaded, as
   * {@link #validate(String, PojoClassFilter...)} does: every such class of all the packages is named.
   *
   * @param packageName
   *     The package name to run the validation against.
   * @param filters
   *     The filter(s) to be used for filtering which classes are to be included in the validation.
   *
   * @return the list of PojoClasses selected, any that were skipped included.
   * @throws com.openpojo.reflection.exception.ReflectionException
   *     when one of the packages holds a class that cannot be loaded.
   */
  List<PojoClass> validateRecursively(String packageName, PojoClassFilter... filters);

}
