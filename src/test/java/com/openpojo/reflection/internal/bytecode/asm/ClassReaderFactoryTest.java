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

package com.openpojo.reflection.internal.bytecode.asm;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.impl.sample.barename.MutableWithAWither;
import org.junit.Assert;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class ClassReaderFactoryTest {

  @Test(expected = UnsupportedOperationException.class)
  public void shouldNotBeAbleToConstruct() {
    try {
      PojoClass pojoClass = PojoClassFactory.getPojoClass(ClassReaderFactory.class);
      org.testng.Assert.assertEquals(1, pojoClass.getPojoConstructors().size());
      InstanceFactory.getLeastCompleteInstance(pojoClass);
    } catch (ReflectionException re) {
      Throwable cause = re.getCause();
      while (cause != null) {
        if (cause instanceof UnsupportedOperationException)
          throw (UnsupportedOperationException) cause;
        cause = cause.getCause();
      }
    }
    Assert.fail("Should have not been able to construct");
  }

  @Test
  public void canCreateClassReader() {
    Assert.assertNotNull("Should not be null", ClassReaderFactory.getClassReader(this.getClass()));
  }

  @Test(expected = ReflectionException.class)
  public void shouldNotBeAbleToCreateClassReader() {
    ClassReaderFactory.getClassReader(null);
  }

  @Test
  public void closesTheClassFileItReads() throws IOException {
    ClassFileTrackingLoader loader = new ClassFileTrackingLoader();

    ClassReaderFactory.getClassReader(loader.define(MutableWithAWither.class));

    Assert.assertTrue("The class file was left open", loader.classFile.closed);
  }

  @Test
  public void anErrorWhileReadingIsNotWrapped() throws IOException {
    ClassFileTrackingLoader loader = new ClassFileTrackingLoader();
    Class<?> copy = loader.define(MutableWithAWither.class);
    loader.failWith = new OutOfMemoryError("reading the class file");

    try {
      ClassReaderFactory.getClassReader(copy);
      Assert.fail("Expected the error");
    } catch (OutOfMemoryError expected) {
      Assert.assertSame(loader.failWith, expected);
    }
  }

  @Test
  public void anExceptionWhileReadingIsWrapped() throws IOException {
    ClassFileTrackingLoader loader = new ClassFileTrackingLoader();
    Class<?> copy = loader.define(MutableWithAWither.class);
    loader.failWith = new IllegalStateException("reading the class file");

    try {
      ClassReaderFactory.getClassReader(copy);
      Assert.fail("Expected a ReflectionException");
    } catch (ReflectionException expected) {
      Assert.assertSame(loader.failWith, expected.getCause());
    }
  }

  /**
   * Defines a copy of a class and hands out its class file as a stream that records whether it was closed.
   */
  private static final class ClassFileTrackingLoader extends ClassLoader {
    private byte[] bytes;
    private ClosingTrackingStream classFile;
    private Throwable failWith;

    private ClassFileTrackingLoader() {
      super(null);
    }

    private Class<?> define(Class<?> template) throws IOException {
      InputStream in = template.getResourceAsStream("/" + template.getName().replace('.', '/') + ".class");
      try {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        for (int read = in.read(buffer); read != -1; read = in.read(buffer))
          out.write(buffer, 0, read);
        bytes = out.toByteArray();
      } finally {
        in.close();
      }
      return defineClass(template.getName(), bytes, 0, bytes.length);
    }

    @Override
    public InputStream getResourceAsStream(String name) {
      if (failWith instanceof Error)
        throw (Error) failWith;
      if (failWith != null)
        throw (RuntimeException) failWith;
      classFile = new ClosingTrackingStream(bytes);
      return classFile;
    }
  }

  private static final class ClosingTrackingStream extends ByteArrayInputStream {
    private boolean closed;

    private ClosingTrackingStream(byte[] bytes) {
      super(bytes);
    }

    @Override
    public void close() throws IOException {
      closed = true;
      super.close();
    }
  }
}
