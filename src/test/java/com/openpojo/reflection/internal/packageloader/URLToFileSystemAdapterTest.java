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
import java.net.MalformedURLException;
import java.net.URL;

import com.openpojo.reflection.exception.ReflectionException;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * @author oshoukry
 */
public class URLToFileSystemAdapterTest {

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
