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

package com.openpojo.reflection.internal.packageloader;

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import com.openpojo.random.RandomFactory;
import com.openpojo.reflection.java.Java;
import com.openpojo.utils.unloadable.WithoutVendor;
import com.openpojo.utils.unloadable.shop.Broken;
import com.openpojo.utils.unloadable.shop.Invoice;
import com.openpojo.utils.unloadable.shop.returns.Refund;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.nullValue;

/**
 * @author oshoukry
 */
public class HelperTest {
  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  @Test
  public void whenChildSubPath_thenSubPath() {
    String somePackage = "com.openpojo.parent";
    String subPackage = "com.openpojo.parent.subpath";

    Assert.assertThat(Helper.getDirectSubPackageName(somePackage, subPackage), is(subPackage));
  }

  @Test
  public void whenNonChildPath_thenNull() {
    String somePackage = "com.openpojo.parent";
    String subPackage = "com.openpojo.subpath";

    Assert.assertThat(Helper.getDirectSubPackageName(somePackage, subPackage), is(nullValue()));
  }

  @Test
  public void whenGrandChildPath_thenChildPath() {
    String somePackage = "com.openpojo.parent";
    String subPackage = "com.openpojo.parent.childpath";
    String grandChild = subPackage + ".grandChild";

    Assert.assertThat(Helper.getDirectSubPackageName(somePackage, grandChild), is(subPackage));
  }

  @Test
  public void whenNonChildPathButNameOverlap_thenNull() {
    String somePackage = "com.openpojo.parent";
    String subPackage = "com.openpojo.parentalso.childpath";
    String grandChild = subPackage + ".grandChild";

    Assert.assertThat(Helper.getDirectSubPackageName(somePackage, grandChild), is(nullValue()));
  }

  @Test
  public void returnsFalseWhenEntryIsNullAndIsClass() {
    Assert.assertFalse("Should return false for isClass and null", Helper.isClass(null));
  }

  @Test
  public void returnsFlaseIfNotEndsWithDotClass() {
    String someEntry = RandomFactory.getRandomValue(String.class);
    Assert.assertFalse("Should not return true for entry not ending with .class [" + someEntry + "]", Helper.isClass(someEntry));
  }

  @Test
  public void whenEndsWithDotClassIsClassIsTrue() {
    String someEntry = RandomFactory.getRandomValue(String.class) + Java.CLASS_EXTENSION;
    Assert.assertTrue("Should return true for entry ending with .class [" + someEntry + "]", Helper.isClass(someEntry));
  }

  @Test
  public void whenClassEndsWithDotClassAndGetFQClassName_ReturnsValidClassName() {
    String someEntry = RandomFactory.getRandomValue(String.class);
    Assert.assertEquals(someEntry, Helper.getFQClassName(someEntry + Java.CLASS_EXTENSION));
  }

  @Test
  public void whenGetFQClassNameReplacePathDelimiters() {
    char slash = Java.PATH_DELIMITER;
    String someEntry = "com" + slash + "package" + slash + "className" + Java.CLASS_EXTENSION;
    String expected = "com.package.className";
    Assert.assertEquals(expected, Helper.getFQClassName(someEntry));

  }

  /**
   * A scan asks the thread's class loader for each class name it read from a jar or a folder (#294).
   */
  @Test
  public void aClassThatCannotBeLinkedStandsAmongTheTypesAndOneTheLoaderLacksIsLeftOut() {
    final String shop = Invoice.class.getPackage().getName();
    final Set<String> classNames = new HashSet<String>(Arrays.asList(Invoice.class.getName(), Broken.class.getName(),
        shop + ".NoSuchClass", Refund.class.getName()));
    final ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
    Thread.currentThread().setContextClassLoader(new WithoutVendor());
    final Set<Type> types;
    try {
      types = Helper.loadClassesFromGivenPackage(classNames, shop);
    } finally {
      Thread.currentThread().setContextClassLoader(contextClassLoader);
    }

    final Set<String> found = new HashSet<String>();
    for (Type type : types)
      found.add(type instanceof UnloadableClass ? ((UnloadableClass) type).getFailure().getMessage()
          : ((Class<?>) type).getName());
    Assert.assertEquals(new HashSet<String>(Arrays.asList(Invoice.class.getName(),
        "Class [" + Broken.class.getName() + "] cannot be loaded: " + whyBrokenDoesNotLoad())), found);
  }

  /**
   * @return what the JVM says of the class whose superclass is missing, in its own words.
   */
  private static String whyBrokenDoesNotLoad() {
    try {
      new WithoutVendor().loadClass(Broken.class.getName());
    } catch (ClassNotFoundException unexpected) {
      throw new AssertionError(unexpected);
    } catch (NoClassDefFoundError missing) {
      Assert.assertThat(missing.getMessage(), containsString("vendor/Base"));
      return missing.toString();
    }
    throw new AssertionError(Broken.class.getName() + " loads without its superclass");
  }

  /**
   * A jar lists its module descriptor and, when it is a multi-release jar, the classes of each Java version under
   * META-INF/versions. Neither is a class of the package its path spells, and asking a class loader for one ends in
   * a NoClassDefFoundError though nothing is missing.
   */
  @Test
  public void aModuleDescriptorAndAnEntryUnderMetaInfAreNotAskedFor() throws Exception {
    final String versioned = "META-INF.versions.9." + Invoice.class.getName();
    final File root = folder.newFolder();
    copyClassFileOfInvoiceTo(new File(root, "module-info.class"));
    copyClassFileOfInvoiceTo(new File(root, versioned.replace('.', '/') + ".class"));
    final ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
    final URLClassLoader holdsBoth = new URLClassLoader(new URL[] { root.toURI().toURL() }, null);
    Thread.currentThread().setContextClassLoader(holdsBoth);
    try {
      Assert.assertEquals(Collections.emptySet(),
          Helper.loadClassesFromGivenPackage(Collections.singleton("module-info"), ""));
      Assert.assertEquals(Collections.emptySet(), Helper.loadClassesFromGivenPackage(Collections.singleton(versioned),
          versioned.substring(0, versioned.lastIndexOf('.'))));
    } finally {
      Thread.currentThread().setContextClassLoader(contextClassLoader);
      holdsBoth.close();
    }
  }

  private static void copyClassFileOfInvoiceTo(File target) throws Exception {
    Assert.assertTrue(target.getParentFile().isDirectory() || target.getParentFile().mkdirs());
    try (InputStream classFile = Invoice.class.getResourceAsStream(Invoice.class.getSimpleName() + ".class")) {
      Files.copy(classFile, target.toPath());
    }
  }
}
