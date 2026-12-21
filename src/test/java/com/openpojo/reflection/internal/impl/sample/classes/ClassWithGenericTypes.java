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

package com.openpojo.reflection.internal.impl.sample.classes;

import java.util.List;
import java.util.Map;

/**
 * @author oshoukry
 */
public class ClassWithGenericTypes {

  @SuppressWarnings("unused")
  private List<ClassWithGenericTypes> parameterizedChildren;

  @SuppressWarnings("unused")
  private Map<String, Integer> parameterizedMap;

  @SuppressWarnings({ "unused", "rawtypes" })
  private List nonparameterizedList;

  @SuppressWarnings("unused")
  private String nonParameterizedString;


}
