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
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.openpojo.reflection.exception.ReflectionException;

/**
 * @author oshoukry
 */
public class URLToFileSystemAdapter {
  private static final String FILE_URL_IN_JAR_URL = "file:";
  private static final String JAR_PROTOCOL = "jar";
  private static final String EMPTY_HOST = "//";
  private static final Pattern ENCODED_BYTES = Pattern.compile("(?:%[0-9a-fA-F]{2})+");

  private final String protocol;
  private final String userInfo;
  private final String host;
  private final String ref;
  private final String query;
  private final String path;
  private final int port;

  public URLToFileSystemAdapter(final URL url) {
    if (url == null)
      throw ReflectionException.getInstance("Null URL not allowed");

    URL location = withoutJarProtocol(url);
    this.userInfo = location.getUserInfo();
    this.host = location.getHost();
    this.ref = url.getRef();
    this.query = url.getQuery();
    this.port = location.getPort();
    this.protocol = location.getProtocol();
    this.path = withoutEmptyHost(location.getHost(), decodeString(location.getPath()));
  }

  /*
   * A jar: URL has no host or folders of its own, so it is read as the file URL inside it. That one names the server
   * when the jar is on a Windows network share, as jar:file://server/share/x.jar!/ does.
   */
  private static URL withoutJarProtocol(URL url) {
    if (!url.getProtocol().equals(JAR_PROTOCOL) || !url.getPath().startsWith(FILE_URL_IN_JAR_URL))
      return url;
    try {
      return new URL(url.getPath());
    } catch (final MalformedURLException malformedURLException) {
      throw ReflectionException.getInstance(malformedURLException.getMessage(), malformedURLException);
    }
  }

  /*
   * URL keeps the empty host of file:////server/share as part of the path, and URI would write it a second time.
   */
  private static String withoutEmptyHost(String host, String path) {
    boolean hasHost = host != null && !host.isEmpty();
    return !hasHost && path.startsWith(EMPTY_HOST + "//") ? path.substring(EMPTY_HOST.length()) : path;
  }

  public URI getAsURI() {
    try {
      return new URI(protocol, userInfo, host, port, path, query, ref);
    } catch (final URISyntaxException uriSyntaxException) {
      throw ReflectionException.getInstance(uriSyntaxException.getMessage(), uriSyntaxException);
    }
  }

  public File getAsFile() {
    URI uri = getAsURI();

    // to handle windows paths i.e. //host_server/path/class, need a way to put the authority section back in
    // the path

    File directory;
    if (uri.getAuthority() != null)
      directory = new File("//" + uri.getAuthority() + uri.getPath());
    else
      directory = new File(uri.getPath());
    return directory;
  }

  /*
   * One character can span several percent-encoded bytes. Let URI decode each run as UTF-8, leaving the rest of the
   * path, including literal plus signs and a trailing percent sign, alone.
   */
  private static String decodeString(String path) {
    Matcher bytes = ENCODED_BYTES.matcher(path);
    StringBuffer decoded = new StringBuffer();
    while (bytes.find()) {
      String text = URI.create(bytes.group()).getPath();
      bytes.appendReplacement(decoded, Matcher.quoteReplacement(text));
    }
    return bytes.appendTail(decoded).toString();
  }
}
