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
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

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
import org.junit.Test;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;

/**
 * Reads classes and jars from a Windows network share (#43, #129).
 * <p>
 * {@code OPENPOJO_UNC_SHARE} holds the UNC path of a share of this project's folder, such as
 * {@code \\server\openpojo}; without it these tests are skipped. CI's Windows leg makes the share and sets it. The
 * server cannot be {@code localhost}, which Java takes for a local path in a file URL.
 */
public class NetworkShareTest {
  private static final String SHARE = System.getenv("OPENPOJO_UNC_SHARE");

  private static final String PROPERTY = NetworkShareTest.class.getName() + ".classPath";

  private final SpyAppender spyAppender = new SpyAppender();

  @Before
  public void setUp() {
    Assume.assumeTrue("OPENPOJO_UNC_SHARE is not set, there is no network share to read", SHARE != null);
    LoggerFactory.setActiveLogger(Log4J2Logger.class);
    spyAppender.startCaptureForLogger(JavaClassPathClassLoader.class);
  }

  @After
  public void tearDown() {
    if (SHARE == null)
      return;
    spyAppender.stopCaptureForLogger(JavaClassPathClassLoader.class);
    System.clearProperty(PROPERTY);
    LoggerFactory.autoDetect();
  }

  @Test
  public void theClassesInAFolderOnTheClassPathAreFound() throws IOException {
    assertDummyPackageIsFound(false);
  }

  /**
   * The text of the URL above, parsed again, has the server as its host.
   */
  @Test
  public void theClassesInAFolderWhoseUrlNamesTheServerAreFound() throws IOException {
    assertDummyPackageIsFound(true);
  }

  @Test
  public void theClassesInAJarAreFound() throws IOException {
    try (ShareClassLoader classLoader = new ShareClassLoader(onTheClassPath("test/sampleJar.zip"), false)) {
      Assert.assertThat(namesOf(scan("com.openpojotest", classLoader)),
          containsInAnyOrder("com.openpojotest.AClass", "com.openpojotest.AndAnotherClass"));
    }
  }

  @Test
  public void aClassInAJarHasASourcePath() throws IOException {
    URL jar = onTheClassPath("test/sampleJar.zip");

    try (ShareClassLoader classLoader = new ShareClassLoader(jar, false)) {
      PojoClass pojoClass = PojoClassFactory.getPojoClass(ClassUtil.loadClass("com.openpojotest.AClass", false,
          classLoader));

      Assert.assertThat(pojoClass.getSourcePath(), startsWith("file://"));
      Assert.assertThat(pojoClass.getSourcePath(), endsWith(jar.getPath() + "!/com/openpojotest/AClass.class"));
    }
  }

  @Test
  public void aJarInAClassPathPropertyIsReadWithoutAWarning() {
    JavaClassPathClassLoader loader = read(new File(SHARE, "test/sampleJar.zip").getPath());

    Assert.assertThat(loader.getClassNames(), hasItem("com.openpojotest.AClass"));
    Assert.assertEquals(Collections.<String>emptyList(), messages(LogEvent.Priority.WARN));
  }

  /**
   * The message is that of an entry skipped for its name, before the disk is asked what it is: on a share that does not
   * answer, each further look could wait for a timeout.
   */
  @Test
  public void anEntryOnAnUnreachableShareIsSkippedAfterOneFailedRead() {
    String unreachable = "\\\\no-such-host.invalid\\share\\classes";

    JavaClassPathClassLoader loader = read(unreachable);

    Assert.assertEquals(Collections.<String>emptySet(), loader.getClassNames());
    Assert.assertEquals(Collections.<String>emptyList(), messages(LogEvent.Priority.WARN));
    Assert.assertEquals(
        Collections.singletonList("Skipping class path entry [" + unreachable + "], it is not a jar or zip"),
        messages(LogEvent.Priority.DEBUG));
  }

  /**
   * The URL Java makes of a class path entry on the share: no host, and the server in the path.
   */
  private static URL onTheClassPath(String path) throws IOException {
    return new URL("file", "", SHARE.replace('\\', '/') + "/" + path);
  }

  private static void assertDummyPackageIsFound(boolean serverAsHost) throws IOException {
    try (ShareClassLoader classLoader = new ShareClassLoader(onTheClassPath("target/test-classes/"), serverAsHost)) {
      List<PojoClass> classes = scan(Persistable.class.getPackage().getName(), classLoader);

      Assert.assertThat(namesOf(classes), containsInAnyOrder(Persistable.class.getName(), Person.class.getName(),
          AnotherPerson.class.getName(), YetAnotherPerson.class.getName()));
      for (PojoClass pojoClass : classes)
        Assert.assertSame(pojoClass.getName(), classLoader, pojoClass.getClazz().getClassLoader());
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

  private static JavaClassPathClassLoader read(String entry) {
    System.setProperty(PROPERTY, entry);
    return JavaClassPathClassLoader.getInstance(PROPERTY);
  }

  private List<String> messages(LogEvent.Priority priority) {
    List<String> messages = new ArrayList<String>();
    for (LogEvent event : spyAppender.getEventsForLogger(JavaClassPathClassLoader.class))
      if (event.getPriority() == priority)
        messages.add(event.getMessage());
    return messages;
  }

  /**
   * Finds resources on the share only, and loads the classes there itself, though the class path has some of them too.
   */
  private static class ShareClassLoader extends URLClassLoader {
    private final boolean serverAsHost;

    ShareClassLoader(URL url, boolean serverAsHost) {
      super(new URL[] { url }, NetworkShareTest.class.getClassLoader());
      this.serverAsHost = serverAsHost;
    }

    @Override
    public Enumeration<URL> getResources(String name) throws IOException {
      List<URL> resources = new ArrayList<URL>();
      for (URL resource : Collections.list(findResources(name)))
        resources.add(serverAsHost ? new URL(resource.toString()) : resource);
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
