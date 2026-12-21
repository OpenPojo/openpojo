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
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.net.JarURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoMethod;
import com.openpojo.reflection.exception.ReflectionException;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.Java;
import com.openpojo.utils.samplejar.SampleJar;
import com.sun.management.UnixOperatingSystemMXBean;
import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author oshoukry
 */
public class JarFileReaderTest {
  private static final String CLASS_NAME = "com.example.Sample";

  @Rule
  public TemporaryFolder folder = new TemporaryFolder();

  @Test
  public void onlyPrivateConstructors() {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(JarFileReader.class);
    for (PojoMethod method : pojoClass.getPojoConstructors()) {
      Assert.assertTrue("Constructor must be private [" + method + "]", method.isPrivate());
    }
  }

  @Test
  public void canCreate() {
    JarFileReader jarFileReader = JarFileReader.getInstance((String)null);
    Assert.assertNotNull(jarFileReader);
  }

  @Test
  public void canCreateUsingInvalidJarFileUrl() {
    JarFileReader jarfileReader = JarFileReader.getInstance((URL) null);
    Assert.assertNotNull(jarfileReader);
    Assert.assertFalse(jarfileReader.isValid());
  }

  @Test
  public void canReadJarUsingURLOrFile() {
    JarFileReader urlJarFileReader = JarFileReader.getInstance(SampleJar.getJarURL());
    JarFileReader filepathJarFileReader = JarFileReader.getInstance(SampleJar.getJarFilePath());

    Assert.assertTrue("Invalid URL JarFile [" + SampleJar.getJarURLPath() + "]", urlJarFileReader.isValid());
    Assert.assertTrue("Invalid filepath JarFile [" + SampleJar.getJarFilePath() + "]", filepathJarFileReader.isValid());

    Set<String> urlClassNames = urlJarFileReader.getClassNames();
    Set<String> filepathClassNames = filepathJarFileReader.getClassNames();
    Assert.assertEquals(urlClassNames.size(), filepathClassNames.size());

    for (String urlEntry : urlClassNames) {
      Assert.assertTrue("Failed to find urlEntry [" + urlEntry + "]", filepathClassNames.contains(urlEntry));
    }
  }

  @Test
  public void shouldReturnFalseWhenInvalidFile() {
    JarFileReader jarFileReader = JarFileReader.getInstance((String)null);
    Assert.assertFalse(jarFileReader.isValid());
  }

  @Test
  public void shouldReturnFalseIfFileIsNotJarFile() throws Exception {
    PojoClass pojoClass = PojoClassFactory.getPojoClass(this.getClass());
    String sourcePath = (new URL(pojoClass.getSourcePath())).getPath();
    JarFileReader jarFileReader = JarFileReader.getInstance(sourcePath);
    Assert.assertFalse(jarFileReader.isValid());
  }

  @Test
  public void isValidReturnsTrueWhenFileIsJar() throws Exception {
    JarFileReader jarFileReader = JarFileReader.getInstance(SampleJar.getJarFilePath());
    Assert.assertTrue(jarFileReader.isValid());
  }

  @Test
  public void canReadEntries() {
    // Java 8 ships rt.jar (about 20,000 classes); Java 9 replaced it with the runtime image, so read JUnit's jar there.
    String jarFile = getJarFile("rt.jar");
    int minimumClasses = 10000;
    if (jarFile == null) {
      jarFile = getJarFileContaining(Test.class);
      minimumClasses = 200;
    }
    Assert.assertNotNull(jarFile);
    JarFileReader jarFileReader = JarFileReader.getInstance(jarFile);
    Assert.assertNotNull(jarFileReader);
    Assert.assertTrue(jarFile + " should be valid", jarFileReader.isValid());
    Set<String> classNames = jarFileReader.getClassNames();
    Assert.assertThat(classNames.size(), Matchers.greaterThan(minimumClasses));
    Assert.assertTrue(classNames.contains(Test.class.getName()) || jarFile.endsWith("rt.jar"));
  }

  @Test
  public void aJarWhoseEntriesFailToListIsNotValid() throws IOException {
    RuntimeException listingFailure = new IllegalStateException("cannot list");
    ListedJar jar = new ListedJar(newJar("half-read.jar", new Manifest()), listingFailure);

    JarFileReader jarFileReader = JarFileReader.getInstance(jar.getURL(false));

    Assert.assertFalse(jarFileReader.isValid());
    Assert.assertSame(listingFailure, jarFileReader.getFailure());
    Assert.assertEquals(Collections.<String>emptySet(), jarFileReader.getClassNames());
  }

  @Test
  public void aJarThatFailsToOpenKeepsWhyAndHasNoClasses() {
    String missing = new File(folder.getRoot(), "missing.jar").getPath();

    JarFileReader jarFileReader = JarFileReader.getInstance(missing);

    Assert.assertFalse(jarFileReader.isValid());
    Assert.assertTrue(String.valueOf(jarFileReader.getFailure()), jarFileReader.getFailure() instanceof IOException);
    Assert.assertEquals(Collections.<String>emptySet(), jarFileReader.getClassNames());
    try {
      jarFileReader.getManifestEntries();
      Assert.fail("Should have thrown, the jar cannot be read");
    } catch (ReflectionException expected) {
      Assert.assertEquals("Failed to load Manifest-File for: " + missing, expected.getMessage());
      Assert.assertSame(jarFileReader.getFailure(), expected.getCause());
    }
  }

  @Test
  public void theJarsReadByPathAreClosed() throws IOException {
    OperatingSystemMXBean system = ManagementFactory.getOperatingSystemMXBean();
    Assume.assumeTrue("Counts open files", system instanceof UnixOperatingSystemMXBean);
    int jars = 100;
    List<String> paths = new ArrayList<String>();
    for (int i = 0; i < jars; i++)
      paths.add(newJar("jar" + i + ".jar", new Manifest()).getPath());
    List<JarFileReader> readers = new ArrayList<JarFileReader>();

    long before = ((UnixOperatingSystemMXBean) system).getOpenFileDescriptorCount();
    for (String path : paths)
      readers.add(JarFileReader.getInstance(path));
    long opened = ((UnixOperatingSystemMXBean) system).getOpenFileDescriptorCount() - before;

    for (JarFileReader reader : readers)
      Assert.assertTrue(reader.getClassNames().contains(CLASS_NAME));
    Assert.assertThat("Files left open by reading " + jars + " jars", opened, Matchers.lessThan(jars / 2L));
  }

  @Test
  public void aJarOpenedForTheReaderOnlyIsClosed() throws IOException {
    ListedJar jar = new ListedJar(newJar("own.jar", new Manifest()), null);

    Assert.assertTrue(JarFileReader.getInstance(jar.getURL(false)).isValid());

    Assert.assertTrue(jar.closed);
  }

  @Test
  public void aJarOpenedForTheReaderOnlyIsClosedWhenItsEntriesFailToList() throws IOException {
    ListedJar jar = new ListedJar(newJar("own.jar", new Manifest()), new IllegalStateException("cannot list"));

    JarFileReader.getInstance(jar.getURL(false));

    Assert.assertTrue(jar.closed);
  }

  @Test
  public void aJarThatFailsToCloseIsStillRead() throws IOException {
    ListedJar jar = new ListedJar(newJar("own.jar", new Manifest()), null);
    jar.closingFailure = new IOException("cannot close");

    JarFileReader jarFileReader = JarFileReader.getInstance(jar.getURL(false));

    Assert.assertTrue(String.valueOf(jarFileReader.getFailure()), jarFileReader.isValid());
    Assert.assertEquals(Collections.singleton(CLASS_NAME), jarFileReader.getClassNames());
  }

  @Test
  public void aJarThatFailsToCloseWithAnUncheckedExceptionIsStillRead() throws IOException {
    ListedJar jar = new ListedJar(newJar("own.jar", new Manifest()), null);
    jar.uncheckedClosingFailure = new IllegalStateException("cannot close");

    JarFileReader jarFileReader = JarFileReader.getInstance(jar.getURL(false));

    Assert.assertTrue(String.valueOf(jarFileReader.getFailure()), jarFileReader.isValid());
  }

  @Test
  public void aJarThatFailsToListAndToCloseKeepsWhyItFailedToList() throws IOException {
    RuntimeException listingFailure = new IllegalStateException("cannot list");
    ListedJar jar = new ListedJar(newJar("own.jar", new Manifest()), listingFailure);
    jar.closingFailure = new IOException("cannot close");

    Assert.assertSame(listingFailure, JarFileReader.getInstance(jar.getURL(false)).getFailure());
  }

  /**
   * As an OutOfMemoryError from a manifest too large for the heap, on JDK 11.
   */
  @Test
  public void anErrorReadingTheManifestDoesNotCostTheClasses() throws IOException {
    ListedJar jar = new ListedJar(newJar("own.jar", new Manifest()), null);
    jar.manifestError = new InternalError("cannot read the manifest");

    JarFileReader jarFileReader = JarFileReader.getInstance(jar.getURL(false));

    Assert.assertTrue(String.valueOf(jarFileReader.getFailure()), jarFileReader.isValid());
    Assert.assertEquals(Collections.singleton(CLASS_NAME), jarFileReader.getClassNames());
    try {
      jarFileReader.getManifestEntries();
      Assert.fail("Should have thrown, the manifest cannot be read");
    } catch (ReflectionException expected) {
      Assert.assertSame(jar.manifestError, expected.getCause());
    }
  }

  @Test
  public void aJarFromAConnectionThatUsesCachesIsNotClosed() throws IOException {
    ListedJar jar = new ListedJar(newJar("shared.jar", new Manifest()), null);
    try {
      Assert.assertTrue(JarFileReader.getInstance(jar.getURL(true)).isValid());

      Assert.assertFalse(jar.closed);
    } finally {
      jar.close();
    }
  }

  @Test
  public void theJarInTheJdkCacheIsLeftOpen() throws IOException {
    URL url = new URL("jar:" + newJar("cached.jar", new Manifest()).toURI() + "!/");
    JarFile cached = ((JarURLConnection) url.openConnection()).getJarFile();
    try {
      Assert.assertTrue(JarFileReader.getInstance(url).isValid());

      Assert.assertSame(cached, ((JarURLConnection) url.openConnection()).getJarFile());
      Assert.assertTrue("Still open", cached.entries().hasMoreElements());
    } finally {
      cached.close();
    }
  }

  @Test
  public void aJarWithoutAManifestHasNoManifestEntries() throws IOException {
    JarFileReader jarFileReader = JarFileReader.getInstance(newJar("no-manifest.jar", null).getPath());

    Assert.assertTrue(jarFileReader.isValid());
    Assert.assertNull(jarFileReader.getFailure());
    Assert.assertEquals(Collections.<String, String>emptyMap(), jarFileReader.getManifestEntries());
    Assert.assertNull(jarFileReader.getManifestEntry("Bundle-Version"));
  }

  @Test
  public void theMainManifestEntriesAreRead() throws IOException {
    Manifest manifest = new Manifest();
    manifest.getMainAttributes().put(new Attributes.Name("Bundle-Version"), "9.1.2");
    manifest.getMainAttributes().put(new Attributes.Name("Empty"), "");

    JarFileReader jarFileReader = JarFileReader.getInstance(newJar("manifest.jar", manifest).getPath());

    Map<String, String> entries = jarFileReader.getManifestEntries();
    Assert.assertEquals(3, entries.size());
    Assert.assertEquals("1.0", entries.get("Manifest-Version"));
    Assert.assertEquals("9.1.2", jarFileReader.getManifestEntry("Bundle-Version"));
    Assert.assertEquals("", jarFileReader.getManifestEntry("Empty"));
    Assert.assertNull(jarFileReader.getManifestEntry("Absent"));
  }

  @Test
  public void aManifestThatFailsToReadDoesNotCostTheClasses() throws IOException {
    File jar = folder.newFile("bad-manifest.jar");
    JarOutputStream out = new JarOutputStream(new FileOutputStream(jar));
    try {
      write(out, JarFile.MANIFEST_NAME, "not a manifest\n\n");
      write(out, "com/example/Sample.class", "");
    } finally {
      out.close();
    }

    JarFileReader jarFileReader = JarFileReader.getInstance(jar.getPath());

    Assert.assertTrue(jarFileReader.isValid());
    Assert.assertEquals(Collections.singleton(CLASS_NAME), jarFileReader.getClassNames());
    try {
      jarFileReader.getManifestEntries();
      Assert.fail("Should have thrown, the manifest cannot be read");
    } catch (ReflectionException expected) {
      Assert.assertEquals("Failed to load Manifest-File for: " + jar.getPath(), expected.getMessage());
      Assert.assertTrue(String.valueOf(expected.getCause()), expected.getCause() instanceof IOException);
    }
  }

  private File newJar(String name, Manifest manifest) throws IOException {
    File jar = folder.newFile(name);
    FileOutputStream file = new FileOutputStream(jar);
    if (manifest != null)
      manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
    JarOutputStream out = manifest == null ? new JarOutputStream(file) : new JarOutputStream(file, manifest);
    try {
      write(out, "com/example/Sample.class", "");
      write(out, "com/example/readme.txt", "");
    } finally {
      out.close();
    }
    return jar;
  }

  private static void write(JarOutputStream out, String entry, String content) throws IOException {
    out.putNextEntry(new JarEntry(entry));
    out.write(content.getBytes("UTF-8"));
    out.closeEntry();
  }

  private String getJarFileContaining(Class<?> type) {
    String jarName = type.getProtectionDomain().getCodeSource().getLocation().getPath();
    return getJarFile(jarName.substring(jarName.lastIndexOf(Java.PATH_DELIMITER) + 1));
  }

  private String getJarFile(String jarFileName) {
    String classPath = System.getProperty("java.class.path");
    classPath += Java.CLASSPATH_DELIMITER + System.getProperty("java.library.path");
    classPath += Java.CLASSPATH_DELIMITER + System.getProperty("java.ext.dirs");
    classPath += Java.CLASSPATH_DELIMITER + System.getProperty("sun.boot.class.path");
    String[] classPathParts = classPath.split(Java.CLASSPATH_DELIMITER);
    for (String entry : classPathParts) {
      if (entry.endsWith(Java.PATH_DELIMITER + jarFileName))
        return entry;
    }
    return null;
  }

  /**
   * A jar that records its closing and can fail to be read or closed, reached through a URL.
   */
  private static class ListedJar extends JarFile {
    private final RuntimeException listingFailure;
    private IOException closingFailure;
    private RuntimeException uncheckedClosingFailure;
    private Error manifestError;
    private boolean closed;

    ListedJar(File file, RuntimeException listingFailure) throws IOException {
      super(file);
      this.listingFailure = listingFailure;
    }

    URL getURL(final boolean cached) throws IOException {
      return new URL(null, "jar:" + new File(getName()).toURI() + "!/", new URLStreamHandler() {
        @Override
        protected URLConnection openConnection(URL url) throws IOException {
          JarURLConnection connection = new JarURLConnection(url) {
            @Override
            public JarFile getJarFile() {
              return ListedJar.this;
            }

            @Override
            public void connect() {
            }
          };
          connection.setUseCaches(cached);
          return connection;
        }
      });
    }

    @Override
    public Enumeration<JarEntry> entries() {
      if (listingFailure != null)
        throw listingFailure;
      return super.entries();
    }

    @Override
    public Manifest getManifest() throws IOException {
      if (manifestError != null)
        throw manifestError;
      return super.getManifest();
    }

    @Override
    public void close() throws IOException {
      closed = true;
      super.close();
      if (uncheckedClosingFailure != null)
        throw uncheckedClosingFailure;
      if (closingFailure != null)
        throw closingFailure;
    }
  }
}
