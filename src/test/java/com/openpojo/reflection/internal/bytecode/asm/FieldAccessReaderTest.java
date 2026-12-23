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

package com.openpojo.reflection.internal.bytecode.asm;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URL;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.internal.impl.sample.barename.MutableWithAWither;
import com.openpojo.reflection.internal.impl.sample.barename.broken.StaticFieldsAndBareNames;
import com.openpojo.reflection.internal.impl.sample.barename.notaccessors.ItemsWithASizeField;
import com.openpojo.reflection.internal.impl.sample.bytecode.$Generated;
import com.openpojo.reflection.internal.impl.sample.bytecode.CallsInACircle;
import com.openpojo.reflection.internal.impl.sample.bytecode.CountedByAnUpdater;
import com.openpojo.reflection.internal.impl.sample.bytecode.ItemsWithASetSize;
import com.openpojo.reflection.internal.impl.sample.bytecode.Ledger;
import com.openpojo.reflection.internal.impl.sample.bytecode.MeasuredBySizes;
import com.openpojo.reflection.internal.impl.sample.bytecode.NamedThroughAConstructorReference;
import com.openpojo.reflection.internal.impl.sample.bytecode.Order;
import com.openpojo.reflection.internal.impl.sample.bytecode.SetSizeTrimsAndSizeSetsTheField;
import com.openpojo.reflection.internal.impl.sample.bytecode.SizedThroughItsSupertype;
import com.openpojo.reflection.internal.impl.sample.bytecode.StringNamed;
import com.openpojo.reflection.internal.impl.sample.bytecode.Table;
import com.openpojo.reflection.internal.impl.sample.bytecode.dollar$sign.Counted;
import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.reflection.java.bytecode.asm.ASMException;
import com.openpojo.reflection.java.bytecode.asm.ASMReadException;
import com.openpojo.utils.classfile.ClassFileVersionLoader;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.endsWith;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.junit.Assert.assertThat;

public class FieldAccessReaderTest {

  @Test
  public void aMethodThatReadsTheFieldReadsIt() throws Exception {
    assertThat(FieldAccessReader.reads(field(MutableWithAWither.class, "name"), "name", new Class<?>[0]),
        is(true));
  }

  @Test
  public void aMethodThatOnlyReadsAnotherFieldDoesNotReadIt() throws Exception {
    assertThat(FieldAccessReader.reads(field(ItemsWithASizeField.class, "size"), "size", new Class<?>[0]),
        is(false));
  }

  @Test
  public void aMethodThatOnlyWritesTheFieldDoesNotReadIt() throws Exception {
    assertThat(FieldAccessReader.reads(field(ItemsWithASizeField.class, "size"), "save", new Class<?>[0]),
        is(false));
  }

  @Test
  public void aStaticAccessorReadsAStaticField() throws Exception {
    assertThat(FieldAccessReader.reads(field(StaticFieldsAndBareNames.class, "count"), "count", new Class<?>[0]),
        is(true));
  }

  @Test
  public void aMethodWithOtherParametersIsNotRead() throws Exception {
    assertThat(FieldAccessReader.reads(field(MutableWithAWither.class, "name"), "name",
        new Class<?>[] { Object.class }), is(false));
  }

  @Test
  public void aClassWithoutAClassFileIsRefusedAsClassReaderFactoryRefusesIt() throws Exception {
    Class<?> withoutClassFile = new ClassFileHidingLoader().define(MutableWithAWither.class);

    try {
      FieldAccessReader.reads(field(withoutClassFile, "name"), "name", new Class<?>[0]);
    } catch (ASMReadException expected) {
      assertThat(expected.getMessage(), startsWith("Cannot open [class " + MutableWithAWither.class.getName()
          + "] with ASM ["));
      assertThat(expected.getMessage(), endsWith("]: java.io.IOException: No class file found"));
      return;
    }
    Assert.fail("Reading a class without a class file did not fail");
  }

  @Test
  public void aClassFileNewerThanASMReadsIsRefusedAsClassReaderFactoryRefusesIt() throws Exception {
    Class<?> newer = new ClassFileVersionLoader(99, MutableWithAWither.class).copyOf(MutableWithAWither.class);

    try {
      FieldAccessReader.reads(field(newer, "name"), "name", new Class<?>[0]);
    } catch (ASMReadException expected) {
      assertThat(expected.getMessage(), startsWith("Cannot open [class " + MutableWithAWither.class.getName()
          + "] with ASM [" + ClassReader.class.getPackage().getImplementationVersion()
          + "]: java.lang.IllegalArgumentException: Unsupported class file "));
      return;
    }
    Assert.fail("Reading a class file newer than ASM reads did not fail");
  }

  @Test
  public void aClassFileASMOpensAndCannotReadToItsEndIsReportedWithTheMethodAndTheField() throws Exception {
    Class<?> damaged = new DamagedClassFileLoader().define(MutableWithAWither.class);

    try {
      FieldAccessReader.writes(field(damaged, "name"), "name", new Class<?>[] { String.class });
    } catch (ReflectionException expected) {
      assertThat(expected.getMessage(), is("Cannot read the bytecode of class [" + MutableWithAWither.class.getName()
          + "] to tell whether [name] writes field [name]"));
      assertThat(expected.getCause(), instanceOf(RuntimeException.class));
      assertThat(ASMException.findIn(expected), nullValue());
      return;
    }
    Assert.fail("Reading a class file that ends too early did not fail");
  }

  @Test
  public void aCastToOrACallOfANestedValueTypeDoesNotReadTheField() throws Exception {
    assertThat(FieldAccessReader.reads(field(Order.class, "total"), "getTotal", new Class<?>[0]), is(false));
  }

  @Test
  public void aSwitchOnANestedEnumDoesNotReadTheField() throws Exception {
    assertThat(FieldAccessReader.reads(field(Order.class, "rank"), "getRank", new Class<?>[0]), is(false));
  }

  @Test
  public void aCallOfANestedClassHandedTheInstanceReadsEveryField() throws Exception {
    assertThat(FieldAccessReader.reads(field(Order.class, "count"), "getCount", new Class<?>[0]), is(true));
  }

  @Test
  public void aCallOfAnInnerClassReadsEveryField() throws Exception {
    assertThat(FieldAccessReader.reads(field(Order.class, "sum"), "getSum", new Class<?>[0]), is(true));
  }

  @Test
  public void aClassWhoseNameStartsWithADollarSignHasNoOtherClassOfThePackageInItsNest() throws Exception {
    assertThat(FieldAccessReader.reads(field($Generated.class, "size"), "getSize", new Class<?>[0]), is(false));
  }

  @Test
  public void aClassInAPackageWhoseNameHasADollarSignHasNoOtherClassOfThePackageInItsNest() throws Exception {
    assertThat(FieldAccessReader.reads(field(Counted.class, "size"), "getSize", new Class<?>[0]), is(false));
  }

  @Test
  public void aCallOnTheInstanceThroughItsSupertypeIsFollowed() throws Exception {
    assertThat(FieldAccessReader.reads(field(SizedThroughItsSupertype.class, "size"), "getSize", new Class<?>[0]),
        is(true));
  }

  @Test
  public void aCallOfAStaticNestedClassTheInstanceWasHandedToReadsEveryField() throws Exception {
    assertThat(FieldAccessReader.reads(field(Ledger.class, "total"), "getTotal", new Class<?>[0]), is(true));
  }

  @Test
  public void aCallThatHandsTheInstanceToAnotherClassReadsEveryField() throws Exception {
    assertThat(FieldAccessReader.reads(field(MeasuredBySizes.class, "size"), "getSize", new Class<?>[0]), is(true));
  }

  @Test
  public void aFieldUpdaterReadsAndWritesEveryField() throws Exception {
    assertThat(FieldAccessReader.reads(field(CountedByAnUpdater.class, "count"), "getCount", new Class<?>[0]),
        is(true));
    assertThat(FieldAccessReader.writes(field(CountedByAnUpdater.class, "count"), "setCount",
        new Class<?>[] { int.class }), is(true));
  }

  @Test
  public void aTopLevelClassOfJava11WhoseNameHasADollarSignIsItsOwnNest() throws Exception {
    Assume.assumeTrue("A class file of Java 11 needs Java 11+", JavaRuntime.featureVersion() >= 11);
    Class<?> proxy = new GeneratedClassLoader().define("com.openpojo.generated.Foo$Proxy",
        topLevelOfJava11CallingAnotherClass("com/openpojo/generated/Foo$Proxy", "com/openpojo/generated/Foo"));

    assertThat(FieldAccessReader.reads(field(proxy, "size"), "getSize", new Class<?>[0]), is(false));
  }

  @Test
  public void methodsThatCallEachOtherWithoutReadingTheFieldDoNotReadIt() throws Exception {
    assertThat(FieldAccessReader.reads(field(CallsInACircle.class, "name"), "name", new Class<?>[0]), is(false));
  }

  @Test
  public void aGenericGetterOverriddenThroughABridgeReadsTheField() throws Exception {
    assertThat(FieldAccessReader.reads(field(StringNamed.class, "name"), "getName", new Class<?>[0]), is(true));
  }

  @Test
  public void keepsNothingOfOpenPojosOnTheClassItReads() throws Exception {
    FieldAccessReader.reads(field(ItemsWithASizeField.class, "size"), "size", new Class<?>[0]);

    Object kept = FieldAccessReader.keptFor(ItemsWithASizeField.class);
    assertThat(kept.getClass().getClassLoader(), nullValue());
  }

  @Test
  public void aSetterThatAssignsTheFieldWritesIt() throws Exception {
    assertThat(FieldAccessReader.writes(field(SetSizeTrimsAndSizeSetsTheField.class, "size"), "size",
        new Class<?>[] { int.class }), is(true));
    assertThat(FieldAccessReader.writes(field(StaticFieldsAndBareNames.class, "count"), "count",
        new Class<?>[] { int.class }), is(true));
  }

  @Test
  public void aSetterThatNeverAssignsTheFieldDoesNotWriteIt() throws Exception {
    assertThat(FieldAccessReader.writes(field(ItemsWithASetSize.class, "size"), "setSize",
        new Class<?>[] { int.class }), is(false));
  }

  @Test
  public void aWitherThatMakesAnInstanceOfTheClassWritesTheField() throws Exception {
    assertThat(FieldAccessReader.writes(field(MutableWithAWither.class, "name"), "name",
        new Class<?>[] { String.class }), is(true));
  }

  @Test
  public void aWitherThatMakesAnInstanceOfTheClassThroughAConstructorReferenceWritesTheField() throws Exception {
    assertThat(FieldAccessReader.writes(field(NamedThroughAConstructorReference.class, "name"), "name",
        new Class<?>[] { String.class }), is(true));
  }

  @Test
  public void anAccessorOfANestedClassThatCallsTheClassEnclosingItUsesTheField() throws Exception {
    assertThat(FieldAccessReader.reads(field(Table.Row.class, "size"), "getSize", new Class<?>[0]), is(true));
    assertThat(FieldAccessReader.writes(field(Table.Row.class, "size"), "setSize", new Class<?>[] { int.class }),
        is(true));
  }

  @Test
  public void aGetterDoesNotWriteTheField() throws Exception {
    assertThat(FieldAccessReader.writes(field(MutableWithAWither.class, "name"), "name", new Class<?>[0]),
        is(false));
  }

  @Test
  public void readsEachClassFileOnce() throws Exception {
    ClassFileCountingLoader loader = new ClassFileCountingLoader();
    Class<?> copy = loader.define(ItemsWithASizeField.class);

    FieldAccessReader.reads(field(copy, "size"), "size", new Class<?>[0]);
    FieldAccessReader.reads(field(copy, "size"), "isChanged", new Class<?>[0]);
    FieldAccessReader.reads(field(copy, "items"), "add", new Class<?>[] { String.class });

    assertThat(loader.classFilesRead, is(1));
  }

  /**
   * @return a top-level class of Java 11, with a field size that getSize() never reads: it calls another class.
   */
  private static byte[] topLevelOfJava11CallingAnotherClass(String name, String other) {
    ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
    writer.visit(Opcodes.V11, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, name, null, "java/lang/Object", null);
    writer.visitField(Opcodes.ACC_PRIVATE, "size", "I", null, null).visitEnd();
    MethodVisitor getSize = writer.visitMethod(Opcodes.ACC_PUBLIC, "getSize", "()I", null, null);
    getSize.visitCode();
    getSize.visitMethodInsn(Opcodes.INVOKESTATIC, other, "count", "()I", false);
    getSize.visitInsn(Opcodes.IRETURN);
    getSize.visitMaxs(0, 0);
    getSize.visitEnd();
    writer.visitEnd();
    return writer.toByteArray();
  }

  private static Field field(Class<?> clazz, String name) throws NoSuchFieldException {
    return clazz.getDeclaredField(name);
  }

  /**
   * Defines a copy of a class whose class file it cannot find, as for a class generated at run time.
   */
  private static final class ClassFileCountingLoader extends ClassLoader {
    private int classFilesRead;

    private ClassFileCountingLoader() {
      super(null);
    }

    private Class<?> define(Class<?> template) throws IOException {
      byte[] bytes = ClassFileHidingLoader.read(classFile(template.getName()));
      return defineClass(template.getName(), bytes, 0, bytes.length);
    }

    @Override
    public InputStream getResourceAsStream(String name) {
      classFilesRead++;
      return FieldAccessReaderTest.class.getClassLoader().getResourceAsStream(name);
    }

    private static InputStream classFile(String className) {
      return FieldAccessReaderTest.class.getClassLoader().getResourceAsStream(className.replace('.', '/') + ".class");
    }
  }

  /**
   * Defines a class from bytes, and serves them as its class file.
   */
  private static final class GeneratedClassLoader extends ClassLoader {
    private String classFile;
    private byte[] bytes;

    private GeneratedClassLoader() {
      super(null);
    }

    private Class<?> define(String name, byte[] bytes) {
      this.classFile = name.replace('.', '/') + ".class";
      this.bytes = bytes;
      return defineClass(name, bytes, 0, bytes.length);
    }

    @Override
    public InputStream getResourceAsStream(String name) {
      return name.equals(classFile) ? new ByteArrayInputStream(bytes) : null;
    }
  }

  /**
   * Defines a copy of a class, and serves its class file cut off after the count of its fields: ASM opens it, which
   * reads the constant pool at its start, and runs past its end while reading the fields.
   */
  private static final class DamagedClassFileLoader extends ClassLoader {
    private byte[] bytes;

    private DamagedClassFileLoader() {
      super(null);
    }

    private Class<?> define(Class<?> template) throws IOException {
      bytes = ClassFileHidingLoader.read(template.getResourceAsStream("/" + template.getName().replace('.', '/')
          + ".class"));
      return defineClass(template.getName(), bytes, 0, bytes.length);
    }

    @Override
    public InputStream getResourceAsStream(String name) {
      int afterTheFieldCount = new ClassReader(bytes).header + 10;
      return new ByteArrayInputStream(bytes, 0, afterTheFieldCount);
    }
  }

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
