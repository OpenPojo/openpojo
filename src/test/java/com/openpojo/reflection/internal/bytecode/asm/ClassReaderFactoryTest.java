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
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.construct.InstanceFactory;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.internal.impl.sample.barename.MutableWithAWither;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.utils.classfile.ClassFileVersionLoader;
import org.junit.Assert;
import org.junit.Test;
import org.objectweb.asm.ClassReader;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.endsWith;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;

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

  @Test(expected = ASMReadException.class)
  public void shouldNotBeAbleToCreateClassReader() {
    ClassReaderFactory.getClassReader(null);
  }

  @Test
  public void aClassFileNewerThanASMReadsIsAReadFailureNamingTheClassASMAndWhatASMSaid() throws Exception {
    Class<?> newer = new ClassFileVersionLoader(99, MutableWithAWither.class).copyOf(MutableWithAWither.class);

    try {
      ClassReaderFactory.getClassReader(newer);
    } catch (ASMReadException expected) {
      assertThat(expected.getMessage(), startsWith("Cannot open [class " + MutableWithAWither.class.getName()
          + "] with ASM [" + asmVersion() + "]: java.lang.IllegalArgumentException: Unsupported class file "));
      assertThat(expected.getMessage(), containsString("99"));
      assertThat(expected.getMessage(), endsWith(". Put an ASM 9 that reads this class file on the test classpath"));
      assertThat(expected.getCause(), instanceOf(IllegalArgumentException.class));
      return;
    }
    Assert.fail("A class file newer than ASM reads was opened");
  }

  @Test
  public void aClassFileASMReadsIsOpenedThroughTheSameLoader() throws Exception {
    Class<?> readable = new ClassFileVersionLoader(52, MutableWithAWither.class).copyOf(MutableWithAWither.class);

    Assert.assertEquals(MutableWithAWither.class.getName().replace('.', '/'),
        ClassReaderFactory.getClassReader(readable).getClassName());
  }

  @Test
  public void aClassWithoutAClassFileIsAReadFailure() {
    Class<?> proxy = Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] { Runnable.class },
        new InvocationHandler() {
          public Object invoke(Object target, Method method, Object[] arguments) {
            return null;
          }
        }).getClass();

    try {
      ClassReaderFactory.getClassReader(proxy);
    } catch (ASMReadException expected) {
      assertThat(expected.getMessage(), startsWith("Cannot open [" + proxy + "] with ASM ["));
      assertThat(expected.getMessage(), endsWith("]: java.io.IOException: No class file found"));
      assertThat(expected.getCause(), instanceOf(IOException.class));
      return;
    }
    Assert.fail("A class without a class file was opened");
  }

  @Test
  public void theASMNamedIsTheOneThatRefusedNotTheOneTheContextClassLoaderSees() throws Exception {
    Class<?> newer = new ClassFileVersionLoader(99, MutableWithAWither.class).copyOf(MutableWithAWither.class);
    Thread thread = Thread.currentThread();
    ClassLoader previous = thread.getContextClassLoader();
    thread.setContextClassLoader(ClassLoader.getSystemClassLoader().getParent());
    try {
      ClassReaderFactory.getClassReader(newer);
    } catch (ASMReadException expected) {
      assertThat(expected.getMessage(), containsString("with ASM [" + asmVersion() + "]: "));
      return;
    } finally {
      thread.setContextClassLoader(previous);
    }
    Assert.fail("A class file newer than ASM reads was opened");
  }

  @Test
  public void anASMWhoseJarNamesNoVersionIsNamedSo() {
    Package withoutAVersion = ClassReaderFactoryTest.class.getPackage();
    Assert.assertNull(withoutAVersion.getImplementationVersion());

    Assert.assertEquals("an unreadable version", ClassReaderFactory.versionOf(withoutAVersion));
  }

  @Test
  public void anASMWhoseLoaderDefinedNoPackageIsNamedSo() {
    Assert.assertEquals("an unreadable version", ClassReaderFactory.versionOf(null));
  }

  @Test
  public void theVersionOfASMIsTheOneItsJarNames() {
    Assert.assertNotNull(asmVersion());
    Assert.assertEquals(asmVersion(), ClassReaderFactory.versionOf(ClassReader.class.getPackage()));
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
      Assert.fail("Expected an ASMReadException");
    } catch (ASMReadException expected) {
      Assert.assertSame(loader.failWith, expected.getCause());
      assertThat(expected.getMessage(), endsWith("]: java.lang.IllegalStateException: reading the class file"));
    }
  }

  private static String asmVersion() {
    return ClassReader.class.getPackage().getImplementationVersion();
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
