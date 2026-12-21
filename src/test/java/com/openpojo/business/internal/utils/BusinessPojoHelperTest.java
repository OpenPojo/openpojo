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

package com.openpojo.business.internal.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.openpojo.business.annotation.BusinessKey;
import com.openpojo.business.internal.cache.BusinessKeyField;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.affirm.Affirm;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class BusinessPojoHelperTest {

  @Test(expected = UnsupportedOperationException.class)
  public void shouldThrowExeptionIfConstructed() throws Throwable {
    PojoClass businessPojoHelper = PojoClassFactory.getPojoClass(BusinessPojoHelper.class);

    List<PojoMethod> pojoConstructors = businessPojoHelper.getPojoConstructors();
    Affirm.affirmEquals("Should have only one constructor", 1, pojoConstructors.size());
    Affirm.affirmTrue("Constructor must be private", pojoConstructors.get(0).isPrivate());

    try {
      businessPojoHelper.getPojoConstructors().get(0).invoke(null, (Object[]) null);
    } catch (ReflectionException re) {
      throw re.getCause().getCause();
    }
  }

  @Test
  public void whenGetBusinessKeyFields_FieldsAreCached() {
    List<BusinessKeyField> businessFields = BusinessPojoHelper.getBusinessKeyFields(DummyBusinessPojo.class);

    Assert.assertEquals(1, businessFields.size());
    Assert.assertSame(businessFields, BusinessPojoHelper.getBusinessKeyFields(DummyBusinessPojo.class));
  }

  @Test
  public void theCachedFieldsCannotBeChanged() {
    List<BusinessKeyField> businessFields = BusinessPojoHelper.getBusinessKeyFields(DummyBusinessPojo.class);
    try {
      businessFields.remove(0);
    } catch (UnsupportedOperationException expected) {
      return;
    }
    Assert.fail("A caller changed the business keys of the class for every other caller");
  }

  @Test
  public void threadsLookingUpAClassAtOnceGetTheSameFields() throws Exception {
    final int threads = 8;
    final CyclicBarrier start = new CyclicBarrier(threads);
    ExecutorService executor = Executors.newFixedThreadPool(threads);
    try {
      List<Future<List<BusinessKeyField>>> lookUps = new ArrayList<Future<List<BusinessKeyField>>>();
      for (int i = 0; i < threads; i++)
        lookUps.add(executor.submit(new Callable<List<BusinessKeyField>>() {
          public List<BusinessKeyField> call() throws Exception {
            start.await(10, TimeUnit.SECONDS);
            return BusinessPojoHelper.getBusinessKeyFields(ConcurrentBusinessPojo.class);
          }
        }));

      List<BusinessKeyField> first = lookUps.get(0).get(30, TimeUnit.SECONDS);
      Assert.assertEquals(1, first.size());
      for (Future<List<BusinessKeyField>> lookUp : lookUps)
        Assert.assertSame(first, lookUp.get(30, TimeUnit.SECONDS));
    } finally {
      executor.shutdownNow();
    }
  }

  private static class ConcurrentBusinessPojo {
    @BusinessKey
    private String name;
  }

  private static class DummyBusinessPojo {
    @BusinessKey
    private String name;
  }
}
