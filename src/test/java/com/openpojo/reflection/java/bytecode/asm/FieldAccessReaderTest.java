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

package com.openpojo.reflection.java.bytecode.asm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URL;

import com.openpojo.reflection.impl.sample.barename.FluentBareNameAccessors;
import com.openpojo.reflection.impl.sample.barename.broken.StaticFieldsAndBareNames;
import com.openpojo.reflection.impl.sample.barename.notaccessors.ItemsWithASizeField;
import com.openpojo.reflection.impl.sample.barename.notaccessors.MutableWithAWither;
import org.junit.Test;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

public class FieldAccessReaderTest {

  @Test
  public void aMethodThatReadsTheFieldReadsIt() throws Exception {
    assertThat(FieldAccessReader.uses(field(MutableWithAWither.class, "name"), "name", new Class<?>[0], false),
        is(true));
  }

  @Test
  public void aMethodThatOnlyReadsAnotherFieldDoesNotReadIt() throws Exception {
    assertThat(FieldAccessReader.uses(field(ItemsWithASizeField.class, "size"), "size", new Class<?>[0], false),
        is(false));
  }

  @Test
  public void aMethodThatReadsTheFieldDoesNotWriteIt() throws Exception {
    assertThat(FieldAccessReader.uses(field(ItemsWithASizeField.class, "size"), "isChanged", new Class<?>[0], true),
        is(false));
    assertThat(FieldAccessReader.uses(field(ItemsWithASizeField.class, "size"), "save", new Class<?>[0], true),
        is(true));
  }

  @Test
  public void aWitherDoesNotWriteTheField() throws Exception {
    assertThat(FieldAccessReader.uses(field(MutableWithAWither.class, "name"), "name",
        new Class<?>[] { String.class }, true), is(false));
  }

  @Test
  public void aFluentSetterWritesTheField() throws Exception {
    assertThat(FieldAccessReader.uses(field(FluentBareNameAccessors.class, "name"), "name",
        new Class<?>[] { String.class }, true), is(true));
  }

  @Test
  public void staticAccessorsReadAndWriteAStaticField() throws Exception {
    Field count = field(StaticFieldsAndBareNames.class, "count");

    assertThat(FieldAccessReader.uses(count, "count", new Class<?>[0], false), is(true));
    assertThat(FieldAccessReader.uses(count, "count", new Class<?>[] { int.class }, true), is(true));
  }

  @Test
  public void aMethodWithOtherParametersIsNotRead() throws Exception {
    assertThat(FieldAccessReader.uses(field(MutableWithAWither.class, "name"), "name",
        new Class<?>[] { Object.class }, false), is(false));
  }

  @Test
  public void aMethodOfAClassWhoseBytecodeCannotBeReadIsTakenToUseTheField() throws Exception {
    Class<?> withoutClassFile = new ClassFileHidingLoader().define(MutableWithAWither.class);

    assertThat(FieldAccessReader.uses(field(withoutClassFile, "name"), "name", new Class<?>[] { String.class },
        true), is(true));
  }

  private static Field field(Class<?> clazz, String name) throws NoSuchFieldException {
    return clazz.getDeclaredField(name);
  }

  /**
   * Defines a copy of a class whose class file it cannot find, as for a class generated at run time.
   */
  private static final class ClassFileHidingLoader extends ClassLoader {
    private ClassFileHidingLoader() {
      super(null);
    }

    private Class<?> define(Class<?> template) throws IOException {
      byte[] bytes = read(template.getResourceAsStream("/" + template.getName().replace('.', '/') + ".class"));
      return defineClass(template.getName(), bytes, 0, bytes.length);
    }

    private static byte[] read(InputStream in) throws IOException {
      try {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        for (int read = in.read(buffer); read != -1; read = in.read(buffer))
          out.write(buffer, 0, read);
        return out.toByteArray();
      } finally {
        in.close();
      }
    }

    @Override
    public URL getResource(String name) {
      return null;
    }
  }
}
