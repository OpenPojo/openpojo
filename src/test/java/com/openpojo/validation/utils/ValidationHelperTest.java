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

package com.openpojo.validation.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoField;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;
import org.junit.Assert;
import org.junit.Test;

/**
 * The deprecated helper answers as it did: its callers inside OpenPojo are gone, its callers outside are not.
 */
@SuppressWarnings("deprecation")
public class ValidationHelperTest {

  @Test
  public void testIsStaticFinal() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(StaticFinalData.class);
    List<PojoField> pojoFields = pojoClass.getPojoFields();
    Assert.assertEquals(4, pojoFields.size());
    for (PojoField fieldEntry : pojoFields) {
      if (fieldEntry.getName().equals("staticAndNotFinal")) {
        Assert.assertTrue("Static and not Final test failed!!",
            fieldEntry.isStatic()
                && !fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("notStaticAndNotFinal")) {
        Assert.assertTrue("Not static OR final test failed!!",
            !fieldEntry.isStatic()
                && !fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("STATIC_AND_FINAL")) {
        Assert.assertTrue("Static AND Final test failed!!!",
            fieldEntry.isStatic()
                && fieldEntry.isFinal()
                && ValidationHelper.isStaticFinal(fieldEntry));
      }
      if (fieldEntry.getName().equals("finalAndNotStatic")) {
        Assert.assertTrue("Final and not Static test failed!!",
            !fieldEntry.isStatic()
                && fieldEntry.isFinal()
                && !ValidationHelper.isStaticFinal(fieldEntry));
      }
    }
  }

  @Test
  public void makesAnInstanceThroughTheFullestOrTheBarestConstructor() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(TwoConstructors.class);

    Assert.assertEquals("fullest", ((TwoConstructors) ValidationHelper.getMostCompleteInstance(pojoClass)).madeBy);
    Assert.assertEquals("barest", ((TwoConstructors) ValidationHelper.getBasicInstance(pojoClass)).madeBy);
  }

  @Test
  public void runsTheRulesAndTheTestersOnAClass() {
    final List<String> ran = new ArrayList<String>();
    Rule rule = new Rule() {
      public void evaluate(PojoClass pojoClass) {
        ran.add("rule on " + pojoClass.getClazz().getSimpleName());
      }
    };
    Tester tester = new Tester() {
      public void run(PojoClass pojoClass) {
        ran.add("tester on " + pojoClass.getClazz().getSimpleName());
      }
    };

    ValidationHelper.runValidation(PojoClassFactory.getPojoClass(TwoConstructors.class),
        Collections.singletonList(rule), Collections.singletonList(tester));

    Assert.assertEquals(Arrays.asList("rule on TwoConstructors", "tester on TwoConstructors"), ran);
  }

  private static class StaticFinalData {

    @SuppressWarnings("unused")
    private static int staticAndNotFinal = 0;

    @SuppressWarnings("unused")
    private int notStaticAndNotFinal;

    @SuppressWarnings("unused")
    private static final int STATIC_AND_FINAL = 0;

    @SuppressWarnings("unused")
    private final int finalAndNotStatic = 0;
  }

  public static class TwoConstructors {
    private final String madeBy;

    public TwoConstructors() {
      madeBy = "barest";
    }

    public TwoConstructors(int size) {
      madeBy = "fullest";
    }
  }
}
