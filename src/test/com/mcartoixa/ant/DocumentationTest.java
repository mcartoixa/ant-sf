/*
 * Copyright 2026 Mathieu Cartoixa.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.mcartoixa.ant;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.apache.tools.ant.IntrospectionHelper;
import org.apache.tools.ant.Task;
import org.junit.Assert;
import org.junit.Test;

/**
 * Checks that the attributes and nested elements documented for each task match
 * those Ant actually accepts.
 *
 * @author Mathieu Cartoixa
 */
public class DocumentationTest {

    private static final Pattern TASKDEF = Pattern.compile("<taskdef name=\"([^\"]+)\" classname=\"([^\"]+)\"");
    private static final Pattern ATTRIBUTE_TABLE = Pattern.compile("<table class=\"attr\">.*?<tbody>(.*?)</tbody>", Pattern.DOTALL);
    private static final Pattern ATTRIBUTE_ROW = Pattern.compile("<tr>\\s*<td>(.*?)</td>", Pattern.DOTALL);
    private static final Pattern NESTED_ELEMENT = Pattern.compile("<h4[^>]*>(.*?)</h4>", Pattern.DOTALL);

    public DocumentationTest() {
    }

    @Test
    public void sfTasksShouldMatchDocumentation() throws IOException, ClassNotFoundException {
        assertDocumentationMatches("src/main/com/mcartoixa/ant/sf/antlib.xml", "docs", "com.mcartoixa.ant.sf.SfTask");
    }

    @Test
    public void sfdxTasksShouldMatchDocumentation() throws IOException, ClassNotFoundException {
        assertDocumentationMatches("src/main/com/mcartoixa/ant/sfdx/antlib.xml", "docs/sfdx", "com.mcartoixa.ant.sfdx.SfdxTask");
    }

    private static void assertDocumentationMatches(final String antlib, final String docDir, final String baseClassName) throws IOException, ClassNotFoundException {
        final List<String> issues = new ArrayList<>();
        final Path docs = Paths.get(docDir);

        final Class<?> baseClass = Class.forName(baseClassName);
        final Set<String> commonAttributes = attributes(baseClass);
        commonAttributes.removeAll(attributes(Task.class));
        final Set<String> commonNestedElements = nestedElements(baseClass);
        compare(issues, "common.html", commonAttributes, documentedAttributes(read(docs.resolve("common.html"))), commonNestedElements, new TreeSet<>());

        final Set<String> taskPages = new TreeSet<>();
        final Matcher taskdef = TASKDEF.matcher(read(Paths.get(antlib)));
        while (taskdef.find()) {
            final String page = taskdef.group(1) + ".html";
            taskPages.add(page);
            final Path pagePath = docs.resolve(page);
            if (!Files.exists(pagePath)) {
                issues.add(page + ": missing");
                continue;
            }

            final Class<?> taskClass = Class.forName(taskdef.group(2));
            final Set<String> taskAttributes = attributes(taskClass);
            taskAttributes.removeAll(attributes(Task.class));
            taskAttributes.removeAll(commonAttributes);
            final Set<String> taskNestedElements = nestedElements(taskClass);
            taskNestedElements.removeAll(commonNestedElements);

            final String html = read(pagePath);
            compare(issues, page, taskAttributes, documentedAttributes(html), taskNestedElements, documentedNestedElements(html));
        }

        try (Stream<Path> files = Files.list(docs)) {
            files.map(p -> p.getFileName().toString())
                .filter(f -> f.endsWith(".html") && !"index.html".equals(f) && !"common.html".equals(f) && !taskPages.contains(f))
                .forEach(f -> issues.add(f + ": no matching task"));
        }

        Assert.assertTrue("Documentation does not match tasks:\n" + String.join("\n", issues), issues.isEmpty());
    }

    private static void compare(final List<String> issues, final String page, final Set<String> attributes, final Set<String> documentedAttributes, final Set<String> nestedElements, final Set<String> documentedNestedElements) {
        reportMissing(issues, page + ": undocumented attributes ", attributes, documentedAttributes);
        reportMissing(issues, page + ": documented attributes not supported ", documentedAttributes, attributes);
        reportMissing(issues, page + ": undocumented nested elements ", nestedElements, documentedNestedElements);
        reportMissing(issues, page + ": documented nested elements not supported ", documentedNestedElements, nestedElements);
    }

    private static void reportMissing(final List<String> issues, final String message, final Set<String> expected, final Set<String> actual) {
        final Set<String> missing = new TreeSet<>(expected);
        missing.removeAll(actual);
        if (!missing.isEmpty()) {
            issues.add(message + missing);
        }
    }

    private static Set<String> attributes(final Class<?> type) {
        return new TreeSet<>(IntrospectionHelper.getHelper(type).getAttributeMap().keySet());
    }

    private static Set<String> nestedElements(final Class<?> type) {
        return new TreeSet<>(IntrospectionHelper.getHelper(type).getNestedElementMap().keySet());
    }

    /** The first cell of each row of the first attribute table. */
    private static Set<String> documentedAttributes(final String html) {
        final Set<String> ret = new TreeSet<>();
        final Matcher table = ATTRIBUTE_TABLE.matcher(html);
        if (table.find()) {
            final Matcher row = ATTRIBUTE_ROW.matcher(table.group(1));
            while (row.find()) {
                ret.add(normalize(row.group(1)));
            }
        }
        return ret;
    }

    /** The h4 headings of the "Parameters specified as nested elements" section. */
    private static Set<String> documentedNestedElements(final String html) {
        final int start = html.indexOf("Parameters specified as nested elements");
        if (start < 0) {
            return new TreeSet<>();
        }
        final int end = html.indexOf("<h3", start);
        final Matcher heading = NESTED_ELEMENT.matcher(html.substring(start, end < 0 ? html.length() : end));
        final Set<String> ret = new TreeSet<>();
        while (heading.find()) {
            ret.add(normalize(heading.group(1)));
        }
        return ret;
    }

    private static String normalize(final String html) {
        return html.replaceAll("<[^>]+>", "").trim().toLowerCase(Locale.ROOT);
    }

    private static String read(final Path path) throws IOException {
        return Files.readString(path);
    }
}
