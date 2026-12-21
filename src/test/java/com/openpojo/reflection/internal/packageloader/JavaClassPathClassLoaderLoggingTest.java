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

package com.openpojo.reflection.internal.packageloader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.java.Java;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import org.junit.After;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.startsWith;

/**
 * A class path entry OpenPojo cannot read as a jar is only worth a warning when it is a jar or zip: the classes in a
 * class path directory, and the jars in an extension folder, are found through the class loader, and a missing folder,
 * another kind of file or a property the running JDK does not set (such as {@code sun.boot.class.path} from JDK 9)
 * costs no class.
 */
public class JavaClassPathClassLoaderLoggingTest {
  private static final String PROPERTY = JavaClassPathClassLoaderLoggingTest.class.getName() + ".classPath";

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  private SpyAppender spyAppender;

  @Before
  public void setUp() {
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    spyAppender = new SpyAppender();
    spyAppender.startCaptureForLogger(JavaClassPathClassLoader.class);
  }

  @After
  public void tearDown() {
    spyAppender.stopCaptureForLogger(JavaClassPathClassLoader.class);
    System.clearProperty(PROPERTY);
    LoggerFactory.autoDetect();
  }

  @Test
  public void aDirectoryIsNotWarnedAbout() throws IOException {
    String directory = folder.newFolder("classes").getAbsolutePath();

    scan(directory);

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString(directory)));
  }

  @Test
  public void aDirectoryNamedLikeAJarIsNotWarnedAbout() throws IOException {
    String directory = folder.newFolder("exploded.jar").getAbsolutePath();

    scan(directory);

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString(directory)));
  }

  @Test
  public void theCurrentDirectoryIsNotWarnedAbout() {
    scan(".");

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString("[.]")));
  }

  @Test
  public void aPropertyTheJdkDoesNotSetIsNotWarnedAbout() {
    JavaClassPathClassLoader.getInstance(PROPERTY + ".unset");

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString(PROPERTY + ".unset")));
  }

  @Test
  public void anEntryThatDoesNotExistIsNotWarnedAbout() {
    String missing = new File(folder.getRoot(), "missing-folder").getAbsolutePath();

    scan(missing);

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString(missing)));
  }

  /**
   * On Windows this looks for the server; elsewhere it is one more file that does not exist.
   */
  @Test
  public void anEntryOnAnUnreachableNetworkShareIsNotWarnedAbout() {
    String unreachable = "\\\\no-such-host.invalid\\share\\classes";

    JavaClassPathClassLoader loader = scan(unreachable);

    Assert.assertThat(loader.getClassNames().size(), is(0));
    assertNoWarnings();
    Assert.assertThat(debugMessages(),
        hasItem("Skipping class path entry [" + unreachable + "], it is not a jar or zip"));
  }

  @Test
  public void aJarThatDoesNotExistIsWarnedAbout() {
    String missing = new File(folder.getRoot(), "missing.jar").getAbsolutePath();

    scan(missing);

    List<String> warnings = messages(LogEvent.Priority.WARN);
    Assert.assertThat(warnings.size(), is(1));
    Assert.assertThat(warnings.get(0), startsWith("Failed to load entries from: [" + missing + "], java."));
  }

  @Test
  public void aJarInAFolderThatCannotBeSearchedIsNotReportedAsMissing() throws IOException {
    File locked = folder.newFolder("locked");
    File jar = new File(locked, "classes.jar");
    writeJar(jar);
    try {
      Assume.assumeTrue("Needs folder permissions", locked.setExecutable(false, false) && !jar.exists());

      scan(jar.getAbsolutePath());
    } finally {
      locked.setExecutable(true);
    }

    List<String> warnings = messages(LogEvent.Priority.WARN);
    Assert.assertThat(warnings.size(), is(1));
    Assert.assertThat(warnings.get(0),
        startsWith("Failed to load entries from: [" + jar.getAbsolutePath() + "], java."));
  }

  @Test
  public void aJarMissingFromTheJdkIsNotWarnedAbout() {
    File jdkLib = new File(System.getProperty("java.home"), "lib");
    String missing = new File(jdkLib, "openpojo-absent.jar").getAbsolutePath();

    scan(missing);

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString(missing)));
  }

  @Test
  public void aJarInsideTheJdkThatFailsToReadIsWarnedAbout() throws IOException {
    File broken = folder.newFile("broken.jar");
    write(broken, "not a zip");
    String javaHome = System.getProperty("java.home");
    System.setProperty("java.home", folder.getRoot().getAbsolutePath());
    try {
      scan(broken.getAbsolutePath());
    } finally {
      System.setProperty("java.home", javaHome);
    }

    Assert.assertThat(messages(LogEvent.Priority.WARN).size(), is(1));
  }

  @Test
  public void aJarMissingFromAFolderNamedLikeTheJdkIsWarnedAbout() {
    String missing = new File(System.getProperty("java.home") + "-other", "missing.jar").getAbsolutePath();

    scan(missing);

    Assert.assertThat(messages(LogEvent.Priority.WARN).size(), is(1));
  }

  @Test
  public void aFileThatIsNotAJarIsNotWarnedAbout() throws IOException {
    File notAJar = folder.newFile("libnative.dylib");
    write(notAJar, "not a zip");

    scan(notAJar.getAbsolutePath());

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString(notAJar.getAbsolutePath())));
  }

  @Test
  public void anEmptyEntryIsNotWarnedAbout() {
    System.setProperty(PROPERTY, "");

    JavaClassPathClassLoader.getInstance(PROPERTY);

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString("empty class path entry")));
  }

  @Test
  public void anEmptyEntryBetweenTwoDelimitersIsNotWarnedAbout() throws IOException {
    String directory = folder.newFolder("dir").getAbsolutePath();

    scan(directory + Java.CLASSPATH_DELIMITER + Java.CLASSPATH_DELIMITER + directory);

    assertNoWarnings();
    Assert.assertThat(debugMessages(), hasItem(containsString("empty class path entry")));
  }

  @Test
  public void aJarThatFailsToReadIsWarnedAbout() throws IOException {
    File broken = folder.newFile("broken.jar");
    write(broken, "not a zip");

    scan(broken.getAbsolutePath());

    List<String> warnings = messages(LogEvent.Priority.WARN);
    Assert.assertThat(warnings.size(), is(1));
    Assert.assertThat(warnings.get(0), containsString(broken.getAbsolutePath()));
  }

  /**
   * The JDK says why, in words that differ between versions, so only the start and the end of the message are fixed.
   */
  @Test
  public void theWarningSaysWhyAJarFailedToRead() throws IOException {
    File broken = folder.newFile("broken.jar");
    write(broken, "not a zip");

    scan(broken.getAbsolutePath());

    Assert.assertThat(messages(LogEvent.Priority.WARN).get(0),
        startsWith("Failed to load entries from: [" + broken.getAbsolutePath() + "], java.util.zip.ZipException: "));
  }

  /**
   * The comment of the entry is not UTF-8: JDK 11 opens such a jar and fails when it lists the entry, JDK 21 refuses to
   * open it.
   */
  @Test
  public void aJarWhoseEntriesFailToListIsWarnedAbout() throws IOException {
    File halfRead = folder.newFile("half-read.jar");
    ZipOutputStream out = new ZipOutputStream(new FileOutputStream(halfRead), Charset.forName("ISO-8859-1"));
    try {
      ZipEntry entry = new ZipEntry("com/example/Sample.class");
      entry.setComment("Caf\u00e9");
      out.putNextEntry(entry);
      out.closeEntry();
    } finally {
      out.close();
    }

    JavaClassPathClassLoader loader = scan(halfRead.getAbsolutePath());

    Assert.assertThat(loader.getClassNames().size(), is(0));
    List<String> warnings = messages(LogEvent.Priority.WARN);
    Assert.assertThat(warnings.size(), is(1));
    Assert.assertThat(warnings.get(0),
        startsWith("Failed to load entries from: [" + halfRead.getAbsolutePath() + "], java."));
  }

  @Test
  public void aJarWithAnUppercaseExtensionThatFailsToReadIsWarnedAbout() throws IOException {
    File broken = folder.newFile("BROKEN.JAR");
    write(broken, "not a zip");

    scan(broken.getAbsolutePath());

    Assert.assertThat(messages(LogEvent.Priority.WARN).size(), is(1));
  }

  @Test
  public void aZipThatFailsToReadIsWarnedAbout() throws IOException {
    File broken = folder.newFile("classes.zip");
    write(broken, "not a zip");

    scan(broken.getAbsolutePath());

    List<String> warnings = messages(LogEvent.Priority.WARN);
    Assert.assertThat(warnings.size(), is(1));
    Assert.assertThat(warnings.get(0), containsString(broken.getAbsolutePath()));
  }

  @Test
  public void aJarIsStillReadWithoutWarnings() throws IOException {
    File jar = folder.newFile("classes.jar");
    writeJar(jar);

    JavaClassPathClassLoader loader = scan(jar.getAbsolutePath());

    Assert.assertThat(loader.getClassNames(), hasItem("com.example.Sample"));
    assertNoWarnings();
    Assert.assertThat(messages(LogEvent.Priority.INFO).size(), is(0));
    Assert.assertThat(debugMessages(), hasItem(containsString(jar.getAbsolutePath())));
  }

  /**
   * Issue #43's Jenkins workspace path: spaces, a percent sign and parentheses are read as they are, not URL-decoded.
   */
  @Test
  public void aJarInAPathWithSpacesPercentAndParenthesesIsRead() throws IOException {
    File jar = new File(folder.newFolder("Mobil kontroll - Deploy (100%)"), "my classes.jar");
    writeJar(jar);

    JavaClassPathClassLoader loader = scan(jar.getAbsolutePath());

    Assert.assertThat(loader.getClassNames(), hasItem("com.example.Sample"));
    assertNoWarnings();
  }

  @Test
  public void aPathOfMixedEntriesWarnsOnlyAboutTheBrokenJar() throws IOException {
    File broken = folder.newFile("broken.jar");
    write(broken, "not a zip");
    String path = folder.newFolder("dir").getAbsolutePath() + Java.CLASSPATH_DELIMITER
        + new File(folder.getRoot(), "gone").getAbsolutePath() + Java.CLASSPATH_DELIMITER
        + broken.getAbsolutePath();

    scan(path);

    List<String> warnings = messages(LogEvent.Priority.WARN);
    Assert.assertThat(warnings.size(), is(1));
    Assert.assertThat(warnings.get(0), containsString(broken.getAbsolutePath()));
  }

  @Test
  public void theDefaultClassPathPropertiesWarnOnlyAboutAJarOrZip() {
    String[] defaults = JavaClassPathClassLoader.getInstance().getClassPathKeys().toArray(new String[0]);

    JavaClassPathClassLoader.getInstance(defaults);

    List<String> notAboutAnArchive = new ArrayList<String>();
    for (String warning : messages(LogEvent.Priority.WARN)) {
      String lowerCase = warning.toLowerCase(Locale.ROOT);
      if (!lowerCase.contains(".jar]") && !lowerCase.contains(".zip]"))
        notAboutAnArchive.add(warning);
    }
    Assert.assertThat(notAboutAnArchive.toString(), notAboutAnArchive.size(), is(0));
  }

  @Test
  public void entriesAreNotLoggedAtInfo() throws IOException {
    scan(folder.newFolder("classes").getAbsolutePath());

    Assert.assertThat(messages(LogEvent.Priority.INFO).size(), is(0));
  }

  private JavaClassPathClassLoader scan(String classPath) {
    System.setProperty(PROPERTY, classPath);
    return JavaClassPathClassLoader.getInstance(PROPERTY);
  }

  private void assertNoWarnings() {
    Assert.assertThat(messages(LogEvent.Priority.WARN).toString(), messages(LogEvent.Priority.WARN).size(), is(0));
  }

  private List<String> debugMessages() {
    return messages(LogEvent.Priority.DEBUG);
  }

  private List<String> messages(LogEvent.Priority priority) {
    List<String> messages = new ArrayList<String>();
    for (LogEvent event : spyAppender.getEventsForLogger(JavaClassPathClassLoader.class))
      if (event.getPriority() == priority)
        messages.add(event.getMessage());
    return messages;
  }

  private static void writeJar(File jar) throws IOException {
    JarOutputStream out = new JarOutputStream(new FileOutputStream(jar));
    try {
      out.putNextEntry(new JarEntry("com/example/Sample.class"));
      out.write(new byte[] { 1 });
      out.closeEntry();
    } finally {
      out.close();
    }
  }

  private static void write(File file, String content) throws IOException {
    FileOutputStream out = new FileOutputStream(file);
    try {
      out.write(content.getBytes("UTF-8"));
    } finally {
      out.close();
    }
  }
}
