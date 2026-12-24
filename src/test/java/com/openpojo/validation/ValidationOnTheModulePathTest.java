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

package com.openpojo.validation;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.utils.modulepath.OpenPojoJar;
import com.openpojo.utils.modulepath.ShopModule;
import com.openpojo.utils.modulepath.shop.Main;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.objectweb.asm.ClassReader;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Validates the {@code shop} module's {@code Item}, whose setter and {@code hashCode} are wrong, its {@code Price},
 * which has no defect and only final fields, and its {@code Brand}, which has no defect and only the field it inherits
 * from {@code Named}, in a JVM of its own three ways: on the class path; on the module path, as
 * the module {@code shop} beside OpenPojo as the module {@code com.openpojo}, with the package exported and not
 * opened; and there again with the package opened to OpenPojo. From Java 26 it runs the opened module twice more in
 * a JVM that denies writes to final fields: without, and with, the flag that allows OpenPojo to write them.
 */
public class ValidationOnTheModulePathTest {
  private static final int TIMEOUT_MINUTES = 2;
  private static final String ITEM = ShopModule.MODEL_PACKAGE + ".Item";
  private static final String PRICE = ShopModule.MODEL_PACKAGE + ".Price";
  private static final String NAMED = ShopModule.MODEL_PACKAGE + ".Named";
  private static final String ADD_OPENS = ShopModule.NAME + "/" + ShopModule.MODEL_PACKAGE + "="
      + OpenPojoJar.MODULE_NAME;
  private static final String DENY_FINAL_FIELD_WRITES = "--illegal-final-field-mutation=deny";
  private static final String ALLOW_OPENPOJO_TO_WRITE = "--enable-final-field-mutation=" + OpenPojoJar.MODULE_NAME;

  @ClassRule
  public static final TemporaryFolder FOLDER = new TemporaryFolder();

  private static Map<String, String> onTheClassPath;
  private static Map<String, String> notOpened;
  private static Map<String, String> opened;
  private static Map<String, String> finalFieldWritesDenied;
  private static Map<String, String> openPojoAllowedToWrite;

  @BeforeClass
  public static void validateTheShopThreeWays() throws Exception {
    Assume.assumeTrue("Modules need Java 9.", JavaRuntime.featureVersion() >= 9);

    String modulePath = OpenPojoJar.in(FOLDER.newFolder("openpojo")).getPath() + File.pathSeparator + asmJar()
        + File.pathSeparator + ShopModule.writeTo(FOLDER.newFolder("shop")).getPath();
    String addModules = "ALL-SYSTEM,org.objectweb.asm";
    String main = ShopModule.NAME + "/" + ShopModule.MAIN_CLASS;

    onTheClassPath = run("-cp", System.getProperty("java.class.path"), ShopModule.MAIN_CLASS);
    notOpened = run("--module-path", modulePath, "--add-modules", addModules, "-m", main);
    opened = run("--module-path", modulePath, "--add-modules", addModules, "--add-opens", ADD_OPENS, "-m", main);
    if (theJvmCanDenyFinalFieldWrites()) {
      finalFieldWritesDenied = run("--module-path", modulePath, "--add-modules", addModules, "--add-opens", ADD_OPENS,
          DENY_FINAL_FIELD_WRITES, "-m", main);
      openPojoAllowedToWrite = run("--module-path", modulePath, "--add-modules", addModules, "--add-opens", ADD_OPENS,
          DENY_FINAL_FIELD_WRITES, ALLOW_OPENPOJO_TO_WRITE, "-m", main);
    }
  }

  @Test
  public void onTheClassPathNeitherIsInANamedModule() {
    Assert.assertEquals("unnamed", onTheClassPath.get("OpenPojo"));
    Assert.assertEquals("unnamed", onTheClassPath.get("Item"));
  }

  @Test
  public void onTheModulePathBothAreInTheirNamedModules() {
    for (Map<String, String> rows : Arrays.asList(notOpened, opened)) {
      Assert.assertEquals(OpenPojoJar.MODULE_NAME, rows.get("OpenPojo"));
      Assert.assertEquals(ShopModule.NAME, rows.get("Item"));
    }
  }

  @Test
  public void whereTheFieldsAreReachedTheSetterThatStoresNothingFails() {
    for (Map<String, String> rows : Arrays.asList(onTheClassPath, opened)) {
      assertThat(rows.get(Main.SETTER), startsWith("java.lang.AssertionError: Setter test failed"));
      assertThat(rows.get(Main.SETTER), containsString(ITEM + ".note"));
    }
  }

  @Test
  public void whereTheFieldsAreReachedTheHashCodeThatUsesAFieldEqualsIgnoresFails() {
    String defect = "java.lang.AssertionError: [" + ITEM + "] hashCode() changed with field [note], which equals()"
        + " ignores";
    for (Map<String, String> rows : Arrays.asList(onTheClassPath, opened)) {
      assertThat(rows.get(Main.EQUALS), startsWith(defect));
      assertThat(rows.get(Main.EQUALS_WITH_RULE), startsWith(defect));
    }
  }

  @Test
  public void whereTheFieldsAreReachedAClassOfFinalFieldsWithoutADefectPasses() {
    for (Map<String, String> rows : Arrays.asList(onTheClassPath, opened))
      Assert.assertEquals(Main.PASSED, rows.get(Main.EQUALS_OF_FINAL_FIELDS));
  }

  @Test
  public void whereTheFieldsAreReachedAClassWithOnlyAnInheritedFieldAndNoDefectPasses() {
    for (Map<String, String> rows : Arrays.asList(onTheClassPath, opened))
      Assert.assertEquals(Main.PASSED, rows.get(Main.EQUALS_OF_AN_INHERITED_FIELD));
  }

  @Test
  public void whereTheFieldsAreReachedTheTesterToldToSkipBothFieldsPasses() {
    for (Map<String, String> rows : Arrays.asList(onTheClassPath, opened))
      Assert.assertEquals(Main.PASSED, rows.get(Main.EQUALS_SKIPPING_BOTH));
  }

  @Test
  public void inAPackageNotOpenedTheSetterTesterFailsOnTheFieldItCannotReach() {
    assertThat(notOpened.get(Main.SETTER), containsString(cannotReach("private java.lang.String " + ITEM + ".name")));
  }

  @Test
  public void inAPackageNotOpenedTheEqualsAndHashCodeTesterFailsOnTheFieldItCannotReach() {
    assertThat(notOpened.get(Main.EQUALS), containsString(cannotReach("private java.lang.String " + ITEM + ".name")));
  }

  @Test
  public void inAPackageNotOpenedTheEqualsAndHashCodeTesterFailsOnTheFinalFieldItCannotReach() {
    assertThat(notOpened.get(Main.EQUALS_OF_FINAL_FIELDS),
        containsString(cannotReach("private final java.lang.String " + PRICE + ".currency")));
  }

  @Test
  public void inAPackageNotOpenedTheEqualsAndHashCodeTesterFailsOnTheInheritedFieldItCannotReach() {
    assertThat(notOpened.get(Main.EQUALS_OF_AN_INHERITED_FIELD),
        containsString(cannotReach("private java.lang.String " + NAMED + ".name")));
  }

  @Test
  public void inAPackageNotOpenedTheEqualsAndHashCodeTesterFailsOnTheFieldItWasToldToSkipAndCannotReach() {
    assertThat(notOpened.get(Main.EQUALS_SKIPPING_BOTH),
        containsString(cannotReach("private java.lang.String " + ITEM + ".name")));
  }

  @Test
  public void inAPackageNotOpenedTheFailureNamesTheFlagThatOpensItToOpenPojo() {
    String flag = "start the test JVM with [--add-opens " + ADD_OPENS + "]";

    assertThat(notOpened.get(Main.SETTER), containsString(flag));
    assertThat(notOpened.get(Main.EQUALS), containsString(flag));
  }

  @Test
  public void inAPackageNotOpenedTheRuleReportsEveryFieldOpenPojoCannotReach() {
    String report = notOpened.get(Main.EQUALS_WITH_RULE);

    assertThat(report, containsString(cannotReach(ITEM + ".name")));
    assertThat(report, containsString(cannotReach(ITEM + ".note")));
  }

  @Test
  public void whereTheJvmDeniesFinalFieldWritesTheFailureNamesTheFlagThatAllowsOpenPojoToWrite() {
    Assume.assumeTrue("Denying final field writes needs Java 26.", theJvmCanDenyFinalFieldWrites());

    assertThat(finalFieldWritesDenied.get(Main.FINAL_FIELD_WRITE),
        containsString("start the test JVM with [" + ALLOW_OPENPOJO_TO_WRITE + "]"));
  }

  @Test
  public void withTheFlagTheFailureNamesOpenPojoWritesTheFinalField() {
    Assume.assumeTrue("Denying final field writes needs Java 26.", theJvmCanDenyFinalFieldWrites());

    Assert.assertEquals(Main.WRITTEN, openPojoAllowedToWrite.get(Main.FINAL_FIELD_WRITE));
  }

  private static boolean theJvmCanDenyFinalFieldWrites() {
    return JavaRuntime.featureVersion() >= 26;
  }

  private static String cannotReach(String field) {
    return "OpenPojo cannot reach [" + field + "]: the JDK refused to make it accessible.";
  }

  private static String asmJar() throws URISyntaxException {
    return new File(ClassReader.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
  }

  /**
   * Starts a JVM with the arguments and waits for it.
   *
   * @return what each row the program printed says, by the row's label.
   */
  private static Map<String, String> run(String... arguments) throws IOException, InterruptedException {
    List<String> command = new ArrayList<String>();
    command.add(new File(new File(System.getProperty("java.home"), "bin"), "java").getPath());
    command.addAll(Arrays.asList(arguments));

    File log = FOLDER.newFile();
    Process process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log).start();
    if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
      process.destroyForcibly();
      Assert.fail(command + " did not finish in " + TIMEOUT_MINUTES + " minutes:\n" + read(log));
    }
    String output = read(log);
    Assert.assertEquals(command + " printed:\n" + output, 0, process.exitValue());

    Map<String, String> rows = new LinkedHashMap<String, String>();
    for (String line : output.split("\\r?\\n")) {
      int separator = line.indexOf(Main.SEPARATOR);
      if (line.startsWith(Main.ROW) && separator > 0)
        rows.put(line.substring(Main.ROW.length(), separator), line.substring(separator + Main.SEPARATOR.length()));
    }
    return rows;
  }

  private static String read(File log) throws IOException {
    return new String(Files.readAllBytes(log.toPath()), "UTF-8");
  }
}
