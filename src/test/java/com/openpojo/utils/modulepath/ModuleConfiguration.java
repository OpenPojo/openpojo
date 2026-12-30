/*
 * Copyright (c) 2010-2027 Osman Shoukry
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

package com.openpojo.utils.modulepath;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;

/**
 * Makes a {@code java.lang.module.Configuration}, which says what modules a JVM would run and where each is, without
 * starting a JVM. Java 9 has the type and the tests are compiled for Java 8, so it is made through reflection and
 * handed out as an {@link Object}.
 */
public final class ModuleConfiguration {

  private ModuleConfiguration() {
  }

  /**
   * @param moduleName
   *     the module to resolve.
   * @param modulePath
   *     the folder or jar that holds it.
   * @return the configuration of that module alone, resolved against the modules this JVM started with.
   */
  public static Object of(String moduleName, File modulePath) throws Exception {
    Class<?> finderType = Class.forName("java.lang.module.ModuleFinder");
    Object finder = finderType.getMethod("of", Path[].class).invoke(null, (Object) new Path[] { modulePath.toPath() });
    Object nowhere = finderType.getMethod("of", Path[].class).invoke(null, (Object) new Path[0]);
    Object parent = ofTheBootLayer();
    return parent.getClass().getMethod("resolve", finderType, finderType, Collection.class)
        .invoke(parent, finder, nowhere, Collections.singleton(moduleName));
  }

  /**
   * @return the configuration of the modules this JVM started with.
   */
  public static Object ofTheBootLayer() throws Exception {
    Object bootLayer = Class.forName("java.lang.ModuleLayer").getMethod("boot").invoke(null);
    return bootLayer.getClass().getMethod("configuration").invoke(bootLayer);
  }
}
