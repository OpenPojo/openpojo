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

package com.openpojo.reflection.java;

/**
 * @author oshoukry
 * @deprecated Constants of OpenPojo's own, not part of the API from 2.0. Use the text itself, such as {@code "."}.
 *     Removed in 2.0.
 */
@Deprecated
public interface Java {
  char PACKAGE_DELIMITER = com.openpojo.reflection.internal.runtime.Java.PACKAGE_DELIMITER;
  char PATH_DELIMITER = com.openpojo.reflection.internal.runtime.Java.PATH_DELIMITER;
  char JAR_FILE_PATH_SEPARATOR = com.openpojo.reflection.internal.runtime.Java.JAR_FILE_PATH_SEPARATOR;
  String CLASS_EXTENSION = com.openpojo.reflection.internal.runtime.Java.CLASS_EXTENSION;
  String PACKAGE_INFO = com.openpojo.reflection.internal.runtime.Java.PACKAGE_INFO;
  String CLASSPATH_DELIMITER = com.openpojo.reflection.internal.runtime.Java.CLASSPATH_DELIMITER;
}
