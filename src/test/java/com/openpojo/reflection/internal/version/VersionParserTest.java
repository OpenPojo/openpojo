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

package com.openpojo.reflection.internal.version;

import java.util.List;

import org.junit.Test;

import static com.openpojo.reflection.internal.version.VersionParser.getVersionParts;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

/**
 * @author oshoukry
 */
public class VersionParserTest {

  @Test
  public void shouldReturnEmptyListForVersionNull() {
    assertThat(getVersionParts(null).size(), is(0));
  }

  @Test
  public void shouldReturnEmptyListForVersionPartsWhenString() {
    assertThat(getVersionParts("SomeString").size(), is(0));
  }

  @Test
  public void shouldReturnMajorWhenOnlyMajorPresent() {
    long major = 5;

    final List<Long> versionParts = getVersionParts("" + major);
    assertThat(versionParts.size(), is(1));
    assertThat(versionParts.get(0), is(major));
  }

  @Test
  public void shouldGetMajorAndMinor() {
    long major = 6;
    long minor = 2;

    final List<Long> versionParts = getVersionParts("" + major + "." + minor);

    assertThat(versionParts.size(), is(2));
    assertThat(versionParts.get(0), is(major));
    assertThat(versionParts.get(1), is(minor));
  }

  @Test
  public void shouldSkipOverStrings() {
    long major = 7;
    long minor = 5;

    final List<Long> versionParts = getVersionParts("" + major + "." + minor + "-BETA");
    assertThat(versionParts.size(), is(2));
    assertThat(versionParts.get(0), is(major));
    assertThat(versionParts.get(1), is(minor));
  }

  @Test
  public void shouldSkipDotsThatAreBetweenStrings() {
    long major = 9;
    long minor = 3;

    final List<Long> versionParts = getVersionParts("" + major + ".BETA." + minor);
    assertThat(versionParts.size(), is(2));
    assertThat(versionParts.get(0), is(major));
    assertThat(versionParts.get(1), is(minor));
  }

  @Test
  public void shouldParseAnOSGiStyleBuildStampWithoutOverflow() {
    final List<Long> versionParts = getVersionParts("9.4.0.v20230326-1242");
    assertThat(versionParts.size(), is(4));
    assertThat(versionParts.get(0), is(9L));
    assertThat(versionParts.get(1), is(4L));
    assertThat(versionParts.get(2), is(0L));
    assertThat(versionParts.get(3), is(202303261242L));
  }
}
