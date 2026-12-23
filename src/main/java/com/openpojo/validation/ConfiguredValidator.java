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

package com.openpojo.validation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.openpojo.log.Logger;
import com.openpojo.log.LoggerFactory;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.registry.internal.ScopedConfiguration;
import com.openpojo.validation.internal.ViolationReport;

final class ConfiguredValidator implements Validator {
  private final Validator validator;
  private final ScopedConfiguration configuration;

  ConfiguredValidator(Validator validator, ScopedConfiguration configuration) {
    this.validator = validator;
    this.configuration = configuration;
  }

  public void validate(PojoClass pojoClass) {
    validate(Collections.singletonList(pojoClass));
  }

  public void validate(List<PojoClass> pojoClasses) {
    ScopedConfiguration previous = enter();
    try {
      validator.validate(builtWithTheConfigurationInUse(pojoClasses));
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  public List<PojoClass> validate(String packageName, PojoClassFilter... filters) {
    ScopedConfiguration previous = enter();
    try {
      return validator.validate(packageName, filters);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  public List<PojoClass> validateRecursively(String packageName, PojoClassFilter... filters) {
    ScopedConfiguration previous = enter();
    try {
      return validator.validateRecursively(packageName, filters);
    } finally {
      ScopedConfiguration.leave(previous);
    }
  }

  /**
   * A validator run from a rule or tester of another keeps the seed and configuration of the one already running, so
   * the seed a failure names repeats every value the run drew.
   *
   * @return what to pass to {@link ScopedConfiguration#leave(ScopedConfiguration)} when the run ends.
   */
  private ScopedConfiguration enter() {
    Logger logger = LoggerFactory.getLogger(Validator.class);
    ScopedConfiguration running = ScopedConfiguration.current();
    if (running != null) {
      logger.warn("A validator was run while a validator was already running on this thread: it uses the seed and"
          + " configuration of the one already running. Run it on its own for it to use what it was built with.");
      return running;
    }
    logger.debug("Validating with random values from {0}", ViolationReport.seedAsBuilderCall(configuration.getSeed()));
    return configuration.enter();
  }

  private List<PojoClass> builtWithTheConfigurationInUse(List<PojoClass> pojoClasses) {
    if (!ScopedConfiguration.current().changesAccessors())
      return pojoClasses;
    List<PojoClass> rebuilt = new ArrayList<PojoClass>(pojoClasses.size());
    for (PojoClass pojoClass : pojoClasses)
      rebuilt.add(PojoClassFactory.getPojoClass(pojoClass.getClazz()));
    return rebuilt;
  }
}
