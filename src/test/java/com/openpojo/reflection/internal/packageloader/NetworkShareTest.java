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
import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Stream;

import com.openpojo.log.LoggerFactory;
import com.openpojo.log.impl.Log4J2Logger;
import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.reflection.java.load.ClassUtil;
import com.openpojo.utils.dummypackage.Persistable;
import com.openpojo.utils.dummypackage.Person;
import com.openpojo.utils.dummypackage.level2.AnotherPerson;
import com.openpojo.utils.dummypackage.level2.level3.YetAnotherPerson;
import com.openpojo.utils.log.LogEvent;
import com.openpojo.utils.log.SpyAppender;
import org.junit.After;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;

/**
 * Reads classes and jars from a Windows network share (#43, #129), by its UNC path and from the drive it is mounted as.
 * <p>
 * Two environment variables name a share of this project's folder: {@code OPENPOJO_UNC_SHARE} by its UNC path, such as
 * {@code \\server\openpojo}, and {@code OPENPOJO_MOUNTED_SHARE} by its drive, such as {@code X:\}. The tests of one
 * that is not set are skipped. CI's Windows leg makes the share and sets both. The server cannot be {@code localhost},
 * which Java takes for a local path in a file URL.
 */
@RunWith(Parameterized.class)
public class NetworkShareTest {
  private static final String PROPERTY = NetworkShareTest.class.getName() + ".classPath";

  private static final String DUMMY_PACKAGE = Persistable.class.getPackage().getName();

  /**
   * Made in this project's folder, so it can also be read through the share.
   */
  @Rule
  public final TemporaryFolder temporaryFolder = new TemporaryFolder(new File("target"));

  private final SpyAppender spyAppender = new SpyAppender();
  private final String variable;
  private final String share;
  private final String folderName;

  private String folder;

  public NetworkShareTest(String variable, String folderName) {
    this.variable = variable;
    this.share = System.getenv(variable);
    this.folderName = folderName;
  }

  /**
   * The second folder is named like issue #43's Jenkins workspace.
   */
  @Parameters(name = "{0}, {1}")
  public static Collection<Object[]> places() {
    return Arrays.asList(new Object[][] {
        { "OPENPOJO_UNC_SHARE", "plain" },
        { "OPENPOJO_UNC_SHARE", "Mobil kontroll - Deploy (100%)" },
        { "OPENPOJO_MOUNTED_SHARE", "plain" },
        { "OPENPOJO_MOUNTED_SHARE", "Mobil kontroll - Deploy (100%)" }
    });
  }

  @Before
  public void setUp() throws IOException {
    Assume.assumeTrue(variable + " is not set, there is no network share to read", share != null);
    File local = temporaryFolder.newFolder(folderName);
    copy(new File("target/test-classes").toPath(), DUMMY_PACKAGE.replace('.', '/'),
        new File(local, "classes").toPath());
    Files.copy(new File("test/sampleJar.zip").toPath(), new File(local, "sample.jar").toPath());
    folder = "target/" + temporaryFolder.getRoot().getName() + "/" + folderName;

    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    spyAppender.startCaptureForLogger(JavaClassPathClassLoader.class);
  }

  @After
  public void tearDown() {
    if (share == null)
      return;
    spyAppender.stopCaptureForLogger(JavaClassPathClassLoader.class);
    System.clearProperty(PROPERTY);
    LoggerFactory.autoDetect();
  }

  @Test
  public void theClassesInAFolderOnTheClassPathAreFound() throws Exception {
    assertDummyPackageIsFound(onTheClassPath("/classes/"), false);
  }

  /**
   * The text of a UNC path's URL, parsed again, has the server as its host. On a mounted drive it is the same URL.
   */
  @Test
  public void theClassesInAFolderAreFoundWhenItsUrlIsParsedAgain() throws Exception {
    assertDummyPackageIsFound(onTheClassPath("/classes/"), true);
  }

  /**
   * File names a UNC path with four slashes, file:////server/share. On a mounted drive it is the URL of the class path.
   */
  @Test
  public void theClassesInAFolderNamedByAFileAreFound() throws Exception {
    assertDummyPackageIsFound(new File(share, folder + "/classes").toURI().toURL(), false);
  }

  @Test
  public void theClassesInAJarAreFound() throws Exception {
    URL jar = onTheClassPath("/sample.jar");

    try (ShareClassLoader classLoader = new ShareClassLoader(jar, false)) {
      Assert.assertThat(namesOf(scan("com.openpojotest", classLoader)),
          containsInAnyOrder("com.openpojotest.AClass", "com.openpojotest.AndAnotherClass"));
    }

    // The scan leaves the jar open in the JDK's cache, and Windows cannot delete an open file.
    ((JarURLConnection) new URL("jar:" + jar + "!/").openConnection()).getJarFile().close();
  }

  @Test
  public void aClassInAJarHasASourcePath() throws Exception {
    assertSourcePathNames(onTheClassPath("/sample.jar"));
  }

  @Test
  public void aClassInAJarNamedByAFileHasASourcePath() throws Exception {
    assertSourcePathNames(new File(share, folder + "/sample.jar").toURI().toURL());
  }

  @Test
  public void aJarInAClassPathPropertyIsReadWithoutAWarning() {
    System.setProperty(PROPERTY, new File(share, folder + "/sample.jar").getPath());

    JavaClassPathClassLoader loader = JavaClassPathClassLoader.getInstance(PROPERTY);

    Assert.assertThat(loader.getClassNames(), hasItem("com.openpojotest.AClass"));
    Assert.assertEquals(Collections.<String>emptyList(), warnings());
  }

  /**
   * The URL Java makes of a class path entry in the folder: no host, and the server or the drive in the path.
   */
  private URL onTheClassPath(String entry) throws IOException, URISyntaxException {
    String root = share.replace('\\', '/').replaceAll("/$", "");
    String encoded = new URI(null, null, folder + entry, null).getRawPath();
    return new URL("file", "", (root.startsWith("/") ? "" : "/") + root + "/" + encoded);
  }

  private static void assertDummyPackageIsFound(URL classes, boolean parsedAgain) throws IOException {
    try (ShareClassLoader classLoader = new ShareClassLoader(classes, parsedAgain)) {
      List<PojoClass> found = scan(DUMMY_PACKAGE, classLoader);

      Assert.assertThat(namesOf(found), containsInAnyOrder(Persistable.class.getName(), Person.class.getName(),
          AnotherPerson.class.getName(), YetAnotherPerson.class.getName()));
      for (PojoClass pojoClass : found)
        Assert.assertSame(pojoClass.getName(), classLoader, pojoClass.getClazz().getClassLoader());
    }
  }

  private static void assertSourcePathNames(URL jar) throws IOException {
    try (ShareClassLoader classLoader = new ShareClassLoader(jar, false)) {
      PojoClass pojoClass = PojoClassFactory.getPojoClass(ClassUtil.loadClass("com.openpojotest.AClass", false,
          classLoader));

      Assert.assertThat(pojoClass.getSourcePath(), startsWith("file://"));
      Assert.assertThat(pojoClass.getSourcePath(), endsWith(jar.getPath() + "!/com/openpojotest/AClass.class"));
    }
  }

  private static List<PojoClass> scan(String packageName, ClassLoader classLoader) {
    ClassLoader original = Thread.currentThread().getContextClassLoader();
    Thread.currentThread().setContextClassLoader(classLoader);
    try {
      return PojoClassFactory.getPojoClassesRecursively(packageName);
    } finally {
      Thread.currentThread().setContextClassLoader(original);
    }
  }

  private static List<String> namesOf(List<PojoClass> classes) {
    List<String> names = new ArrayList<String>();
    for (PojoClass pojoClass : classes)
      names.add(pojoClass.getName());
    return names;
  }

  private List<String> warnings() {
    List<String> warnings = new ArrayList<String>();
    for (LogEvent event : spyAppender.getEventsForLogger(JavaClassPathClassLoader.class))
      if (event.getPriority() == LogEvent.Priority.WARN)
        warnings.add(event.getMessage());
    return warnings;
  }

  private static void copy(Path from, String subFolder, Path to) throws IOException {
    try (Stream<Path> paths = Files.walk(from.resolve(subFolder))) {
      for (Path path : (Iterable<Path>) paths::iterator) {
        Path target = to.resolve(from.relativize(path));
        Files.createDirectories(target.getParent());
        Files.copy(path, target);
      }
    }
  }

  /**
   * Finds resources on the share only, and loads the classes there itself, though the class path has some of them too.
   */
  private static class ShareClassLoader extends URLClassLoader {
    private final boolean parsedAgain;

    ShareClassLoader(URL url, boolean parsedAgain) {
      super(new URL[] { url }, NetworkShareTest.class.getClassLoader());
      this.parsedAgain = parsedAgain;
    }

    @Override
    public Enumeration<URL> getResources(String name) throws IOException {
      List<URL> resources = new ArrayList<URL>();
      for (URL resource : Collections.list(findResources(name)))
        resources.add(parsedAgain ? new URL(resource.toString()) : resource);
      return Collections.enumeration(resources);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
      if (findResource(name.replace('.', '/') + ".class") == null)
        return super.loadClass(name, resolve);
      synchronized (getClassLoadingLock(name)) {
        Class<?> loaded = findLoadedClass(name);
        return loaded == null ? findClass(name) : loaded;
      }
    }
  }
}
