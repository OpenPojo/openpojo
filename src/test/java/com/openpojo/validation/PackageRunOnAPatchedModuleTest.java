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
import java.util.Map;

import com.openpojo.reflection.internal.runtime.JavaRuntime;
import com.openpojo.utils.modulepath.DepotModule;
import com.openpojo.utils.modulepath.JavaProgram;
import com.openpojo.utils.modulepath.OpenPojoJar;
import com.openpojo.utils.modulepath.depot.Checks;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.MatcherAssert.assertThat;

/**
 * Scans and validates a package of the {@code depot} module in a JVM of its own, two ways.
 * <p>
 * As Maven's Surefire runs a project whose main code has a {@code module-info.java}: the main code on the module
 * path, the test folder patched into the module and on the class path, OpenPojo on the class path. The test folder
 * has a class in the package of the main code's {@code Crate}, so for that package the JVM's class loader names the
 * test folder alone. Only that package is opened to OpenPojo, as Surefire opens the packages the test folder has.
 * <p>
 * And with the main code as a jar on the module path that has no entry for a folder, not patched: for its packages
 * the class loader names nothing.
 */
public class PackageRunOnAPatchedModuleTest {
  @ClassRule
  public static final TemporaryFolder FOLDER = new TemporaryFolder();

  private static Map<String, String> testFolderPatchedIn;
  private static Map<String, String> jarWithoutFolderEntries;

  @BeforeClass
  public static void runTheDepotsChecksBothWays() throws Exception {
    Assume.assumeTrue("Modules need Java 9.", JavaRuntime.featureVersion() >= 9);

    String openPojo = OpenPojoJar.in(FOLDER.newFolder("openpojo")).getPath();
    String addOpens = DepotModule.NAME + "/" + DepotModule.MODEL_PACKAGE + "=ALL-UNNAMED";

    File mainCode = DepotModule.writeMainCodeTo(FOLDER.newFolder("classes"));
    File testFolder = DepotModule.writeTestFolderTo(FOLDER.newFolder("test-classes"));
    testFolderPatchedIn = run("--module-path", mainCode.getPath(),
        "--class-path", openPojo + File.pathSeparator + testFolder.getPath(),
        "--patch-module", DepotModule.NAME + "=" + testFolder.getPath(),
        "--add-opens", addOpens, "--add-reads", DepotModule.NAME + "=ALL-UNNAMED",
        "--add-modules", "ALL-MODULE-PATH", DepotModule.PROGRAM);

    File jar = DepotModule.writeMainCodeAsJarTo(FOLDER.newFolder("jar"));
    File program = DepotModule.writeProgramTo(FOLDER.newFolder("program"));
    jarWithoutFolderEntries = run("--module-path", jar.getPath(),
        "--class-path", openPojo + File.pathSeparator + program.getPath(),
        "--add-opens", addOpens, "--add-modules", "ALL-MODULE-PATH", DepotModule.PROGRAM);
  }

  @Test
  public void aScanFindsTheMainCodeBesideTheTestFolderPatchedIntoItsModule() {
    Assert.assertEquals("[Crate, CrateCheck]", testFolderPatchedIn.get(Checks.SCAN));
  }

  @Test
  public void aRecursiveScanFindsThePackageThatOnlyTheMainCodeHas() {
    Assert.assertEquals("[Crate, CrateCheck, Label]", testFolderPatchedIn.get(Checks.RECURSIVE_SCAN));
  }

  @Test
  public void aPackageRunValidatesTheMainCodeOfAPatchedModule() {
    Assert.assertEquals("[Crate]", testFolderPatchedIn.get(Checks.VALIDATION));
  }

  @Test
  public void aRecursivePackageRunFailsOnThePackageTheBuildDidNotOpenAndNamesTheFlagThatOpensIt() {
    assertThat(testFolderPatchedIn.get(Checks.RECURSIVE_VALIDATION), containsString("start the test JVM with "
        + "[--add-opens " + DepotModule.NAME + "/" + DepotModule.INNER_PACKAGE + "=ALL-UNNAMED]"));
  }

  @Test
  public void aScanFindsTheClassesOfAModuleJarWithoutFolderEntries() {
    Assert.assertEquals("[Crate]", jarWithoutFolderEntries.get(Checks.SCAN));
    Assert.assertEquals("[Crate, Label]", jarWithoutFolderEntries.get(Checks.RECURSIVE_SCAN));
  }

  @Test
  public void aPackageRunValidatesTheClassesOfAModuleJarWithoutFolderEntries() {
    Assert.assertEquals("[Crate]", jarWithoutFolderEntries.get(Checks.VALIDATION));
  }

  private static Map<String, String> run(String... arguments) throws Exception {
    return JavaProgram.rows(JavaProgram.run(FOLDER.newFile(), arguments), Checks.ROW, Checks.SEPARATOR);
  }
}
