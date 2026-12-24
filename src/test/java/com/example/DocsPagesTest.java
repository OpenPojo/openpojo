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

package com.example;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.openpojo.reflection.PojoClass;
import com.openpojo.reflection.PojoClassFilter;
import com.openpojo.reflection.impl.PojoClassFactory;
import com.openpojo.validation.rule.Rule;
import com.openpojo.validation.test.Tester;
import org.junit.Assert;
import org.junit.Test;

/**
 * Keeps docs/pages in step with the code: what the pages list and quote must exist.
 */
public class DocsPagesTest {
  private static final Path PAGES = Paths.get("docs", "pages");
  private static final Pattern HEADING = Pattern.compile("^##+ (.*)$", Pattern.MULTILINE);
  private static final Pattern CODE = Pattern.compile("`([^`]+)`");
  private static final Pattern DIAGRAM = Pattern.compile("```mermaid\n(.*?)```", Pattern.DOTALL);
  private static final Pattern CLASS_NAME = Pattern.compile("\\b[A-Z][a-z]+(?:[A-Z][a-z]+)+\\b");
  private static final Pattern INCLUDE = Pattern.compile("--8<-- \"([^\":]+)(?::([\\w-]+))?\"");
  private static final Pattern SECTION = Pattern.compile("--8<-- \\[start:([\\w-]+)\\]");
  private static final Pattern SVG = Pattern.compile("<svg\\b.*?</svg>", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
  private static final Pattern SVG_ADDRESS =
      Pattern.compile("[\\s\"']((?:xlink:)?href)\\s*=\\s*[\"']?([^\"'\\s>]*)", Pattern.CASE_INSENSITIVE);
  /** Where the pages' includes are looked up, in the order of snippets' base_path in mkdocs.yml. */
  private static final Path[] SAMPLES = {Paths.get("src", "test", "java", "com", "example"),
      Paths.get("src", "test", "java17", "com", "example"), Paths.get(".")};

  /**
   * Each message a heading of the troubleshooting page quotes is in OpenPojo's source; "…" stands for any text, and
   * the parts around it must be in one file.
   */
  @Test
  public void troubleshootingQuotesMessagesOpenPojoGives() throws IOException {
    List<String> sources = sources();
    List<String> missing = new ArrayList<String>();
    int quoted = 0;
    Matcher heading = HEADING.matcher(read(PAGES.resolve("troubleshooting.md")));
    while (heading.find()) {
      Matcher code = CODE.matcher(heading.group(1));
      while (code.find()) {
        quoted++;
        if (!inOneSource(sources, code.group(1).split("…")))
          missing.add(code.group(1));
      }
    }
    Assert.assertTrue("too few messages found: " + quoted, quoted > 15);
    Assert.assertTrue("not in src/main/java: " + missing, missing.isEmpty());
  }

  /**
   * Every class a diagram of the site names, such as {@code PojoClassFactory}, is in OpenPojo's source, so a rename
   * fails the build instead of leaving a diagram behind.
   */
  @Test
  public void diagramsNameClassesThatExist() throws IOException {
    Set<String> classes = new HashSet<String>();
    try (Stream<Path> files = Files.walk(Paths.get("src", "main", "java"))) {
      for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList()))
        classes.add(file.getFileName().toString().replace(".java", ""));
    }
    List<String> missing = new ArrayList<String>();
    int named = 0;
    try (Stream<Path> pages = Files.walk(PAGES)) {
      for (Path page : pages.filter(path -> path.toString().endsWith(".md")).collect(Collectors.toList())) {
        Matcher diagram = DIAGRAM.matcher(read(page));
        while (diagram.find()) {
          Matcher name = CLASS_NAME.matcher(diagram.group(1));
          while (name.find()) {
            named++;
            if (!classes.contains(name.group()))
              missing.add(PAGES.relativize(page) + ": " + name.group());
          }
        }
      }
    }
    Assert.assertTrue("too few classes found in diagrams: " + named, named > 10);
    Assert.assertTrue("diagrams name classes not in src/main/java: " + missing, missing.isEmpty());
  }

  /**
   * Every include in a page names a file that exists and, when it names a section, a section the file opens and
   * closes, so renaming a sample fails the build here, not when the site is published.
   */
  @Test
  public void includesNameSamplesThatExist() throws IOException {
    List<String> broken = new ArrayList<String>();
    for (Map.Entry<String, Path> include : includes().entrySet()) {
      String[] parts = include.getKey().split(":", 2);
      Path sample = sample(parts[0]);
      if (sample == null)
        broken.add(include.getValue() + ": " + include.getKey() + " (no such file)");
      else if (parts.length == 2 && !(read(sample).contains("--8<-- [start:" + parts[1] + "]")
          && read(sample).contains("--8<-- [end:" + parts[1] + "]")))
        broken.add(include.getValue() + ": " + include.getKey() + " (no such section)");
    }
    Assert.assertTrue("includes with nothing to include: " + broken, broken.isEmpty());
  }

  /**
   * Every section a sample marks is shown on a page, so no sample is kept up to date for nobody.
   */
  @Test
  public void everySampleSectionIsShown() throws IOException {
    Set<String> shown = includes().keySet();
    List<String> unshown = new ArrayList<String>();
    int sections = 0;
    for (Path base : new Path[] {SAMPLES[0], SAMPLES[1]})
      try (Stream<Path> files = Files.walk(base)) {
        for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
          Matcher section = SECTION.matcher(read(file));
          while (section.find()) {
            sections++;
            String name = base.relativize(file).toString().replace('\\', '/') + ":" + section.group(1);
            if (!shown.contains(name))
              unshown.add(name);
          }
        }
      }
    Assert.assertTrue("too few sections found: " + sections, sections > 20);
    Assert.assertTrue("sections no page includes: " + unshown, unshown.isEmpty());
  }

  /**
   * The reference lists every public rule, tester and filter.
   */
  @Test
  public void referenceListsEveryRuleTesterAndFilter() throws IOException {
    String page = read(PAGES.resolve("reference/rules-and-testers.md"));
    List<String> missing = new ArrayList<String>();
    for (String pkg : new String[] {"com.openpojo.validation.rule.impl", "com.openpojo.validation.test.impl",
        "com.openpojo.reflection.filters"})
      for (PojoClass pojoClass : PojoClassFactory.getPojoClasses(pkg, publicConcrete()))
        if (!page.contains("`" + pojoClass.getClazz().getSimpleName() + "`"))
          missing.add(pojoClass.getClazz().getSimpleName());
    Assert.assertTrue("not in reference/rules-and-testers.md: " + missing, missing.isEmpty());
  }

  /**
   * An address inside a drawing a page holds as {@code <svg>} is written as {@code xlink:href}. The theme's instant
   * navigation sets {@code href} on every element that has one, an SVG element's cannot be set, and so a page with
   * one is never shown when a reader follows a link to it. Zensical 0.1.7 does this (zensical/zensical#1276 on
   * GitHub); once a release fixes it, {@code href} is right again and this test can go.
   */
  @Test
  public void addressesInsideAnSvgAreXlinkHref() throws IOException {
    List<String> plain = new ArrayList<String>();
    int addresses = 0;
    try (Stream<Path> pages = Files.walk(PAGES)) {
      for (Path page : pages.filter(path -> path.toString().endsWith(".md")).collect(Collectors.toList())) {
        Matcher svg = SVG.matcher(read(page));
        while (svg.find()) {
          Matcher address = SVG_ADDRESS.matcher(svg.group());
          while (address.find()) {
            addresses++;
            if (address.group(1).equalsIgnoreCase("href"))
              plain.add(PAGES.relativize(page) + ": " + address.group(2));
          }
        }
      }
    }
    Assert.assertTrue("no address found inside an <svg>", addresses > 0);
    Assert.assertTrue("href inside an <svg>, write xlink:href: " + plain, plain.isEmpty());
  }

  /**
   * @return each include of the pages, such as {@code tutorial/FirstTest.java:test}, with a page it is on.
   */
  private static Map<String, Path> includes() throws IOException {
    Map<String, Path> includes = new LinkedHashMap<String, Path>();
    try (Stream<Path> pages = Files.walk(PAGES)) {
      for (Path page : pages.filter(path -> path.toString().endsWith(".md")).collect(Collectors.toList())) {
        Matcher include = INCLUDE.matcher(read(page));
        while (include.find())
          includes.put(include.group(1) + (include.group(2) == null ? "" : ":" + include.group(2)),
              PAGES.relativize(page));
      }
    }
    return includes;
  }

  private static Path sample(String name) {
    for (Path base : SAMPLES)
      if (Files.isRegularFile(base.resolve(name)))
        return base.resolve(name);
    return null;
  }

  private static PojoClassFilter publicConcrete() {
    return pojoClass -> pojoClass.isConcrete() && Modifier.isPublic(pojoClass.getClazz().getModifiers())
        && (Rule.class.isAssignableFrom(pojoClass.getClazz()) || Tester.class.isAssignableFrom(pojoClass.getClazz())
        || PojoClassFilter.class.isAssignableFrom(pojoClass.getClazz()));
  }

  private static boolean inOneSource(List<String> sources, String[] parts) {
    for (String source : sources) {
      boolean all = true;
      for (String part : parts)
        all &= source.contains(part);
      if (all)
        return true;
    }
    return false;
  }

  private static List<String> sources() throws IOException {
    try (Stream<Path> files = Files.walk(Paths.get("src", "main", "java"))) {
      List<String> sources = new ArrayList<String>();
      for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList()))
        sources.add(read(file));
      return sources;
    }
  }

  private static String read(Path file) throws IOException {
    // Git for Windows may check the pages out with CRLF; the patterns here expect LF
    return new String(Files.readAllBytes(file), StandardCharsets.UTF_8).replace("\r\n", "\n");
  }
}
