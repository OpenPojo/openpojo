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

package com.openpojo.reflection.impl;

import java.lang.reflect.Field;

import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.impl.sample.barename.notaccessors.MutableWithAWither;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class FieldUsesTest {

  @Test
  public void withASMAWitherIsSeenToLeaveTheFieldAlone() throws Exception {
    assertThat(FieldUses.mayWrite(nameField(), wither()), is(false));
    assertThat(FieldUses.mayRead(nameField(), PojoMethodFactory.getMethod(MutableWithAWither.class, "name")), is(true));
  }

  @Test
  public void withoutASMEveryMethodIsTakenToUseTheField() throws Exception {
    boolean asmUsable = false;
    assertThat(FieldUses.mayWrite(nameField(), wither(), asmUsable), is(true));
  }

  private static Field nameField() throws NoSuchFieldException {
    return MutableWithAWither.class.getDeclaredField("name");
  }

  private static PojoMethod wither() {
    return PojoMethodFactory.getMethod(MutableWithAWither.class, "name", String.class);
  }
}
