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

package com.openpojo;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.openpojo.validation.ValidatorBuilder;
import org.junit.Assert;
import org.junit.Test;
import org.objectweb.asm.ClassReader;

/**
 * Keeps OpenPojo's components apart (#208): core, testing and identity may each become a jar of their own, so none may
 * use a type from another's {@code internal} packages. The packages of one component may share theirs.
 * <br>
 * The class files are read rather than the sources, so a use in a signature or in a name given as a string counts too.
 * They do not show an import only Javadoc uses, or a name put together at run time. A constant is copied into the class
 * that reads it, and shows only because javac also leaves an entry for the class it came from.
 */
public class InternalPackagesTest {
  private static final int CONSTANT_UTF8 = 1;

  private static final Map<String, String> COMPONENT_BY_PACKAGE = new HashMap<String, String>();

  static {
    for (String core : Arrays.asList("log", "random", "reflection", "registry"))
      COMPONENT_BY_PACKAGE.put(core, "core");
    COMPONENT_BY_PACKAGE.put("validation", "testing");
    COMPONENT_BY_PACKAGE.put("business", "identity");
  }

  /**
   * The uses across components that are meant to stay, each a type and the internal type it uses. Every entry is one
   * more thing core has to export to testing once they are separate jars, so add one only when no API will do.
   */
  private static final List<String> FRIENDS = Arrays.asList(
      "validation.ConfiguredValidator uses registry.internal.ScopedConfiguration",
      "validation.ValidatorBuilder uses reflection.internal.bytecode.asm.ASMRequirement",
      "validation.ValidatorBuilder uses reflection.internal.version.Version",
      "validation.ValidatorBuilder uses registry.internal.ScopedConfiguration",
      "validation.affirm.AffirmationFactory uses reflection.internal.facade.FacadeFactory",
      "validation.internal.DefaultValidator uses reflection.internal.runtime.Accessibility",
      "validation.internal.DefaultValidator uses reflection.internal.runtime.JavaTypes",
      "validation.internal.DefaultValidator uses reflection.internal.service.StrictPackageScan",
      "validation.rule.impl.NoInaccessibleFieldsRule uses reflection.internal.runtime.Accessibility",
      "validation.rule.impl.TestClassMustBeProperlyNamedRule uses reflection.internal.runtime.ClassUtil",
      "validation.test.impl.AccessorHint uses reflection.internal.impl.AccessorSearch",
      "validation.test.impl.AccessorHint uses registry.internal.ScopedConfiguration",
      "validation.test.impl.EqualsAndHashCodeTester uses reflection.internal.construct.ConstructorArguments",
      "validation.test.impl.EqualsAndHashCodeTester uses reflection.internal.construct.ConstructorBinder",
      "validation.test.impl.EqualsAndHashCodeTester uses reflection.internal.construct.ConstructorBinding",
      "validation.test.impl.EqualsAndHashCodeTester uses reflection.internal.construct.ConstructorBindings",
      "validation.test.impl.EqualsAndHashCodeTester uses reflection.internal.runtime.JavaRuntime",
      "validation.test.impl.EqualsAndHashCodeTester uses reflection.internal.type.Primitives",
      "validation.test.impl.GeneratedMethods uses reflection.internal.bytecode.asm.SubClassDefinition",
      "validation.test.impl.GeneratedMethods uses reflection.internal.runtime.Accessibility",
      "validation.test.impl.GetterTester uses reflection.internal.construct.ConstructorBinder",
      "validation.test.impl.GetterTester uses reflection.internal.construct.ConstructorBinding",
      "validation.test.impl.GetterTester uses reflection.internal.construct.ConstructorBindings",
      "validation.test.impl.SerializableTester uses reflection.internal.runtime.JavaRuntime",
      "validation.test.impl.ToStringTester uses reflection.internal.runtime.JavaTypes"
  );

  /**
   * The name of an internal type, as a class file writes it: with slashes in a class entry, a descriptor or a
   * signature, and with dots in a string.
   */
  private static final Pattern INTERNAL_TYPE =
      Pattern.compile("com([./])openpojo\\1((?:\\w+\\1)+?internal\\1(?:\\w+\\1)*\\w+)");

  @Test
  public void noComponentUsesTheInternalPackagesOfAnother() throws Exception {
    SortedSet<String> uses = usesAcrossComponents();

    SortedSet<String> notAllowed = new TreeSet<String>(uses);
    notAllowed.removeAll(FRIENDS);
    Assert.assertEquals("Uses of another component's internal types that are not in the friend list",
        Collections.<String>emptySet(), notAllowed);

    SortedSet<String> outdated = new TreeSet<String>(FRIENDS);
    outdated.removeAll(uses);
    Assert.assertEquals("Friend list entries for uses that are gone", Collections.<String>emptySet(), outdated);
  }

  @Test
  public void anInternalTypeIsFoundInEachFormAClassFileNamesItIn() {
    assertInternalTypes("com/openpojo/registry/internal/Scope", "registry.internal.Scope");
    assertInternalTypes("com/openpojo/reflection/internal/impl/Search$Kind", "reflection.internal.impl.Search");
    assertInternalTypes("com.openpojo.reflection.internal.impl.Search", "reflection.internal.impl.Search");
    assertInternalTypes("(Lcom/openpojo/a/internal/B;[Lcom/openpojo/a/C;)Lcom/openpojo/a/internal/D;",
        "a.internal.B", "a.internal.D");
    assertInternalTypes("Ljava/util/List<+Lcom/openpojo/a/internal/B<TT;>;>;", "a.internal.B");
  }

  @Test
  public void anyOtherNameIsNotAnInternalType() {
    assertInternalTypes("com/openpojo/validation/ValidatorBuilder");
    assertInternalTypes("com/openpojo/reflection/internalised/Search");
    assertInternalTypes("sun/security/krb5/internal/KerberosTime");
  }

  @Test
  public void aTypeInNoComponentIsNamed() {
    for (String type : Arrays.asList("Type", "unknown.internal.Type")) {
      String failure = null;
      try {
        componentOf(type);
      } catch (AssertionError expected) {
        failure = expected.getMessage();
      }
      Assert.assertEquals("Say which component the package of " + type + " belongs to", failure);
    }
  }

  private static void assertInternalTypes(String constant, String... expected) {
    Assert.assertEquals(constant, new TreeSet<String>(Arrays.asList(expected)), internalTypesIn(constant));
  }

  private static SortedSet<String> usesAcrossComponents() throws IOException, URISyntaxException {
    Path classes = Paths.get(ValidatorBuilder.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Path root = classes.resolve("com").resolve("openpojo");
    List<Path> classFiles;
    try (Stream<Path> files = Files.walk(root)) {
      classFiles = files.filter(file -> file.toString().endsWith(".class")).collect(Collectors.toList());
    }

    SortedSet<String> uses = new TreeSet<String>();
    for (Path classFile : classFiles) {
      String user = topLevel(root.relativize(classFile).toString().replace(".class", "").replaceAll("[/\\\\]", "."));
      for (String constant : textConstantsOf(Files.readAllBytes(classFile)))
        for (String used : internalTypesIn(constant))
          if (!componentOf(user).equals(componentOf(used)))
            uses.add(user + " uses " + used);
    }
    return uses;
  }

  private static String componentOf(String type) {
    String component = COMPONENT_BY_PACKAGE.get(type.split("\\.")[0]);
    Assert.assertNotNull("Say which component the package of " + type + " belongs to", component);
    return component;
  }

  private static SortedSet<String> internalTypesIn(String constant) {
    SortedSet<String> types = new TreeSet<String>();
    Matcher matcher = INTERNAL_TYPE.matcher(constant);
    while (matcher.find())
      types.add(matcher.group(2).replace('/', '.'));
    return types;
  }

  private static String topLevel(String type) {
    return type.contains("$") ? type.substring(0, type.indexOf('$')) : type;
  }

  /**
   * Every CONSTANT_Utf8 of a class file: the names, descriptors, signatures and strings it holds.
   */
  private static List<String> textConstantsOf(byte[] classFile) {
    ClassReader reader = new ClassReader(classFile);
    List<String> constants = new ArrayList<String>();
    for (int item = 1; item < reader.getItemCount(); item++) {
      int offset = reader.getItem(item);
      // 0 is the unused slot after a long or a double; the byte before an entry is its tag.
      if (offset > 0 && reader.readByte(offset - 1) == CONSTANT_UTF8)
        constants.add(
            new String(classFile, offset + 2, reader.readUnsignedShort(offset), StandardCharsets.UTF_8));
    }
    return constants;
  }
}
