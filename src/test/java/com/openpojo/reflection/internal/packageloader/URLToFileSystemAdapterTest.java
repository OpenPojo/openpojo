/*
 * Copyright (c) 2010-2027 Osman Shoukry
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
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * @author oshoukry
 */
public class URLToFileSystemAdapterTest {

  @Rule
  public final TemporaryFolder temporaryFolder = new TemporaryFolder();

  private String pathSeperator = "/";
  private String rootPrefix = "/";
  private boolean isWindows = false;

  @Before
  public void setup() {
    String os = System.getProperty("os.name");
    if (os.toLowerCase().contains("windows")) {
      isWindows = true;
      pathSeperator = "\\";
      rootPrefix = new File("/").getAbsolutePath();
    }
  }

  @Test(expected = ReflectionException.class)
  public void whenNullURLShouldThrowException() {
    new URLToFileSystemAdapter(null);
  }

  // java.net.URL accepts an underscore in the host on every JDK; java.net.URI rejects it as a server authority.
  // (A host with spaces stopped working here on JDK 21, where URL itself rejects it.)
  @Test
  public void invalidURLShouldThrowException() throws MalformedURLException {
    URLToFileSystemAdapter urlToFileSystemAdapter = new URLToFileSystemAdapter(new URL("file://bad_host/path"));
    try {
      urlToFileSystemAdapter.getAsURI();
      Assert.fail("Invalid URL should've failed to transfer to URI");
    } catch (ReflectionException ignored) {
    }
  }

  @Test
  public void whenURLendsWithPercentDoNotExcape() {
    validateURLtoExpectedFilePath(rootPrefix + "apps%", "file:///apps%");
  }

  @Test
  public void whenURLHasPercent20TurnToSpaces() {
    validateURLtoExpectedFilePath(rootPrefix + "WithOne Two Spaces", "file:///WithOne%20Two%20Spaces");
  }

  @Test
  public void aScanFindsClassesInANonAsciiFolderAndPackage() throws Exception {
    assumeFoldersCanBeNamed("café+東京", "élève");
    Path classes = temporaryFolder.newFolder("café+東京", "classes").toPath();
    Path folder = Files.createDirectory(classes.resolve("élève"));
    Files.write(folder.resolve("One.class"), theClassOne());

    ClassLoader original = Thread.currentThread().getContextClassLoader();
    URL root = asTheClassPathNames(classes.toFile());
    try (URLClassLoader loader = new URLClassLoader(new URL[] { root }, original)) {
      Thread.currentThread().setContextClassLoader(loader);
      Assert.assertSame(loader.loadClass("élève.One"),
          PojoClassFactory.getPojoClasses("élève").get(0).getClazz());
    } finally {
      Thread.currentThread().setContextClassLoader(original);
    }
  }

  @Test
  public void theSourcePathOfAClassInANonAsciiFolderKeepsItsCharacters() throws Exception {
    assumeFoldersCanBeNamed("café+東京", "élève");
    Path classes = temporaryFolder.newFolder("café+東京", "classes").toPath();
    Files.write(Files.createDirectory(classes.resolve("élève")).resolve("One.class"), theClassOne());

    try (URLClassLoader loader = new URLClassLoader(new URL[] { asTheClassPathNames(classes.toFile()) })) {
      String sourcePath = PojoClassFactory.getPojoClass(loader.loadClass("élève.One")).getSourcePath();

      Assert.assertTrue(sourcePath, sourcePath.endsWith("/café+東京/classes/élève/One.class"));
    }
  }

  /**
   * ASMDetector finds a jar this way, to read its manifest: from the source path of one of the jar's classes.
   */
  @Test
  public void theSourcePathOfAClassInAJarBelowANonAsciiFolderLeadsBackToTheJar() throws Exception {
    assumeFoldersCanBeNamed("café+東京");
    File jar = new File(temporaryFolder.newFolder("café+東京"), "lib.jar");
    try (JarOutputStream entries = new JarOutputStream(new FileOutputStream(jar))) {
      entries.putNextEntry(new JarEntry("élève/One.class"));
      entries.write(theClassOne());
    }

    try (URLClassLoader loader = new URLClassLoader(new URL[] { asTheClassPathNames(jar) })) {
      String sourcePath = PojoClassFactory.getPojoClass(loader.loadClass("élève.One")).getSourcePath();

      Assert.assertTrue(sourcePath, sourcePath.endsWith("/café+東京/lib.jar!/élève/One.class"));
      JarFileReader jarFileReader = JarFileReader.getInstance(JarFileReader.getJarFileNameFromURLPath(sourcePath));
      Assert.assertEquals(Collections.singleton("élève.One"), jarFileReader.getClassNames());
    }
  }

  @Test
  public void aClassInAJarBelowANonAsciiFolderKeepsItsCharacters() throws MalformedURLException {
    URL url = new URL("jar:file:/caf%C3%A9/my.jar!/%C3%A9l%C3%A8ve/One.class");

    Assert.assertEquals("file:///café/my.jar!/élève/One.class", new URLToFileSystemAdapter(url).getAsURI().toString());
  }

  @Test
  public void aPathIsDecodedOnlyOnceAndKeepsLiteralPlusSigns() {
    validateURLtoExpectedFilePath(rootPrefix + "café+%20$", "file:///caf%C3%A9+%2520%24");
  }

  @Test
  public void aPercentThatTwoHexDigitsDoNotFollowIsKept() {
    validateURLtoExpectedFilePath(rootPrefix + "50%off%4", "file:///50%off%4");
  }

  /**
   * A class loader's URLs escape a path as UTF-8, and URLClassLoader refuses one that does not. Bytes escaped from
   * another charset, as Path.toUri() writes %E9 for an e acute under a Latin-1 locale, are not guessed at: each
   * malformed sequence becomes U+FFFD, the replacement character.
   */
  @Test
  public void escapedBytesThatAreNotUtf8BecomeTheReplacementCharacter() {
    validateURLtoExpectedFilePath(rootPrefix + "caf\uFFFD", "file:///caf%E9");
  }

  @Test
  public void whenOnWindowsMountedShouldPreserveServerAuthority() {
    String expectedFilePath = pathSeperator + "ourserver.com" + pathSeperator + "A Server Path";
    if (isWindows)
      expectedFilePath = pathSeperator + expectedFilePath;
    validateURLtoExpectedFilePath(expectedFilePath, "file://ourserver.com/A%20Server%20Path/");
  }

  @Test
  public void theServerOfAFolderOnANetworkShareIsNamedOnce() throws MalformedURLException {
    URL url = new URL("file://ourserver.com/share/classes/");

    Assert.assertEquals("file://ourserver.com/share/classes/", new URLToFileSystemAdapter(url).getAsURI().toString());
  }

  /**
   * The URL Java makes of a class in a class path jar: the server is in the text of the file URL inside it.
   */
  @Test
  public void aClassInAJarOnANetworkShareKeepsItsServer() throws MalformedURLException {
    URL url = new URL("jar:file://ourserver.com/A%20Share/my.jar!/com/Sample.class");

    Assert.assertEquals("file://ourserver.com/A%20Share/my.jar!/com/Sample.class",
        new URLToFileSystemAdapter(url).getAsURI().toString());
  }

  @Test
  public void aFolderWithSpacesOnAMountedDriveKeepsItsDriveAndSpaces() throws MalformedURLException {
    URLToFileSystemAdapter adapter = new URLToFileSystemAdapter(new URL("file:/X:/A%20Folder%20(100%25)/classes/"));

    Assert.assertEquals("file:///X:/A%20Folder%20(100%25)/classes/", adapter.getAsURI().toString());
    Assert.assertEquals(new File("/X:/A Folder (100%)/classes"), adapter.getAsFile());
  }

  /**
   * The URL File.toURI() makes of a UNC path: no host, and the server in the path after four slashes.
   */
  @Test
  public void aUrlWithTheServerInItsPathStaysAsItIs() throws MalformedURLException {
    for (String fileUrl : new String[] { "file:////ourserver.com/share/classes/", "file:////ourserver.com/my.jar!/" }) {
      Assert.assertEquals(fileUrl, new URLToFileSystemAdapter(new URL(fileUrl)).getAsURI().toString());
    }
    Assert.assertEquals("file:////ourserver.com/my.jar!/",
        new URLToFileSystemAdapter(new URL("jar:file:////ourserver.com/my.jar!/")).getAsURI().toString());
  }

  @Test
  public void theSlashesAfterAServerStayAsTheyAre() throws MalformedURLException {
    URL url = new URL("file://ourserver.com////share/classes/");

    Assert.assertEquals("file://ourserver.com////share/classes/",
        new URLToFileSystemAdapter(url).getAsURI().toString());
  }

  @Test
  public void aJarUrlWhoseFileUrlIsMalformedShouldThrowException() throws MalformedURLException {
    URL url = new URL(null, "jar:file://ourserver.com:port/my.jar!/", new URLStreamHandler() {
      @Override
      protected URLConnection openConnection(URL ignored) {
        return null;
      }
    });
    try {
      new URLToFileSystemAdapter(url);
      Assert.fail("Should have thrown, the port is not a number");
    } catch (ReflectionException expected) {
      Assert.assertTrue(String.valueOf(expected.getCause()), expected.getCause() instanceof MalformedURLException);
    }
  }

  private static byte[] theClassOne() {
    ClassWriter writer = new ClassWriter(0);
    writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "élève/One", null, "java/lang/Object", null);
    writer.visitEnd();
    return writer.toByteArray();
  }

  /**
   * Skips the test where the JVM cannot give a folder these names. Started in a locale whose charset lacks their
   * characters, as C lacks them all and Latin-1 lacks 東京, java.io.File writes a ? for each such character and
   * java.nio.file refuses the name.
   */
  private static void assumeFoldersCanBeNamed(String... names) {
    for (String name : names) {
      try {
        Paths.get(name);
      } catch (InvalidPathException unmappable) {
        Assume.assumeNoException(unmappable);
      }
    }
  }

  /**
   * File.toURI() escapes a name as UTF-8 in every locale, as the URLs of the class path do. Path.toUri() escapes the
   * bytes of the locale's charset, and on macOS decomposes an accented letter on JDKs before 21.
   */
  private static URL asTheClassPathNames(File folderOrJar) throws MalformedURLException {
    return new URL(folderOrJar.toURI().toASCIIString());
  }

  private void validateURLtoExpectedFilePath(String expectedFilePath, String url) {
    try {
      URLToFileSystemAdapter urlToFileSystemAdapter = new URLToFileSystemAdapter(new URL(url));
      String absolutePath = urlToFileSystemAdapter.getAsFile().getAbsolutePath();
      Assert.assertEquals(expectedFilePath, absolutePath);
    } catch (MalformedURLException e) {
      Assert.fail("Exception encountered: " + e);
      e.printStackTrace();
    }
  }
}
