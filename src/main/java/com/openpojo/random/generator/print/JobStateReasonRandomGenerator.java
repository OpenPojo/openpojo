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

package com.openpojo.random.generator.print;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.print.attribute.standard.JobStateReason;

import com.openpojo.random.RandomGenerator;
import com.openpojo.reflection.exception.ReflectionException;

/**
 * Picks one of the public JobStateReason constants. JobStateReason has only a protected constructor, which strong
 * encapsulation (JDK 16+) does not let OpenPojo call.
 *
 * @author oshoukry
 */
public class JobStateReasonRandomGenerator implements RandomGenerator {
  private static final JobStateReasonRandomGenerator INSTANCE = new JobStateReasonRandomGenerator();
  private static final Random RANDOM = new Random();
  private final List<JobStateReason> reasons;

  private JobStateReasonRandomGenerator() {
    List<JobStateReason> constants = new ArrayList<JobStateReason>();
    for (Field field : JobStateReason.class.getFields()) {
      if (Modifier.isStatic(field.getModifiers()) && field.getType() == JobStateReason.class) {
        try {
          constants.add((JobStateReason) field.get(null));
        } catch (IllegalAccessException e) {
          throw ReflectionException.getInstance(e.getMessage(), e);
        }
      }
    }
    reasons = Collections.unmodifiableList(constants);
  }

  public static JobStateReasonRandomGenerator getInstance() {
    return INSTANCE;
  }

  public Collection<Class<?>> getTypes() {
    return Collections.<Class<?>>singletonList(JobStateReason.class);
  }

  public Object doGenerate(Class<?> type) {
    return reasons.get(RANDOM.nextInt(reasons.size()));
  }
}
