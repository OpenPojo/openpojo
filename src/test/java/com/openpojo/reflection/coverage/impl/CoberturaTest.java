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

package com.openpojo.reflection.coverage.impl;

import com.openpojo.reflection.internal.adapt.CoberturaPojoClassAdapter;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class CoberturaTest {

  @Test
  public void shouldHaveCoberturaPojoClassAdapter() {
    Assert.assertEquals(CoberturaPojoClassAdapter.class, Cobertura.getInstance().getPojoClassAdapter().getClass());
  }

  @Test
  public void shouldHaveNoFilter() {
    Assert.assertNull(Cobertura.getInstance().getPojoClassFilter());
  }

  @Test
  public void nameIsCobertura() {
    Assert.assertEquals("Cobertura", Cobertura.getInstance().getName());
  }

  @Test
  public void coverageClassNameIs__netDOTsourceforgeDOTcoberturaDOTcoveragedataDOTLightClassmapListener() {
    Assert.assertEquals("net.sourceforge.cobertura.coveragedata.LightClassmapListener",
        Cobertura.getInstance().getCoverageClassName());
  }
}
