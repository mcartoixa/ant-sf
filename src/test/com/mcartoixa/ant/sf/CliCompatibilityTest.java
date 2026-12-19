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
package com.mcartoixa.ant.sf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.IntrospectionHelper;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.types.EnumeratedAttribute;
import org.apache.tools.ant.types.Reference;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Checks the command lines built by every task against the commands and flags
 * of the Salesforce CLI installed in the directory given by the
 * <code>sf.home</code> system property.
 *
 * <p>Each task is configured once with every value of each of its attributes,
 * and once with each of its nested elements specified twice, to see how lists
 * are passed.</p>
 *
 * @author Mathieu Cartoixa
 */
public class CliCompatibilityTest {

    /** A command line built by a task. */
    private static final class Run {

        /* default */ Run(final String description, final List<String> command, final List<String> arguments) {
            this.description = description;
            this.command = command;
            this.arguments = arguments;
        }

        /* default */ final String description;
        /* default */ final List<String> command;
        /* default */ final List<String> arguments;
    }

    /** A flag as it appears on a command line, with its value if it has one. */
    private static final class Occurrence {

        /* default */ Occurrence(final String flag, final String value) {
            this.flag = flag;
            this.value = value;
        }

        /* default */ final String flag;
        /* default */ final String value;
    }

    private static final String ANTLIB = "src/main/com/mcartoixa/ant/sf/antlib.xml";
    private static final Pattern TASKDEF = Pattern.compile("<taskdef name=\"([^\"]+)\" classname=\"([^\"]+)\"");

    /** Values given to the two occurrences of each nested element. */
    private static final String[] ITEMS = { "item1", "item2" };

    /** A value holding both nested elements, separated by a comma. */
    private static final Pattern COMMA_JOINED_ITEMS = Pattern.compile(ITEMS[0] + "[^,]*,.*" + ITEMS[1]);

    /** Settings some tasks need before they can build a command line. */
    private static final Map<String, Map<String, String>> BASELINES = Map.of(
            "apex-run", Map.of("file", "script.apex"),
            "apex-run-test", Map.of("todir", "results"),
            "data-import-tree", Map.of("plan", "plan.json")
    );

    private static final String REFERENCE_ID = "cli-compatibility-reference";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    public CliCompatibilityTest() {
    }

    @Before
    public void setUp() throws IOException {
        for (final String item : ITEMS) {
            folder.newFile(item + ".json");
        }
    }

    @Test
    public void tasksShouldMatchCliCommands() throws IOException, ReflectiveOperationException {
        final String sfHome = System.getProperty("sf.home");
        Assert.assertTrue(
                "The Salesforce CLI could not be found in \"" + sfHome + "\": run the tests through build.cmd or build.sh, which install it and set SF_HOME",
                sfHome != null && Files.isDirectory(Paths.get(sfHome, "node_modules"))
        );
        final Map<String, JSONObject> commands = loadCommands(Paths.get(sfHome));
        final Map<String, String> aliases = new HashMap<>();
        commands.forEach((id, c) -> {
            final JSONArray a = c.optJSONArray("aliases");
            for (int i = 0; a != null && i < a.length(); i++) {
                aliases.put(a.getString(i), id);
            }
        });

        final Set<String> issues = new TreeSet<>();
        final Matcher taskdef = TASKDEF.matcher(Files.readString(Paths.get(ANTLIB)));
        while (taskdef.find()) {
            final String taskName = taskdef.group(1);
            final Class<?> taskClass = Class.forName(taskdef.group(2));
            final Map<String, Set<String>> flagsByCommand = new HashMap<>();
            for (final Run run : runs(taskName, taskClass, issues)) {
                final String id = String.join(":", run.command);
                final JSONObject command = commands.get(id);
                if (command == null) {
                    final String target = aliases.get(id);
                    issues.add(taskName + ": command \"" + String.join(" ", run.command) + "\" " + (target == null ? "does not exist" : "is only an alias of \"" + target.replace(':', ' ') + "\""));
                    continue;
                }
                checkRun(taskName, run, command, issues, flagsByCommand.computeIfAbsent(id, k -> new TreeSet<>()));
            }
            flagsByCommand.forEach((id, used) -> {
                final JSONObject flags = commands.get(id).getJSONObject("flags");
                for (final String name : flags.keySet()) {
                    final JSONObject flag = flags.getJSONObject(name);
                    if (flag.optBoolean("required") && !flag.optBoolean("hidden") && !used.contains(name)) {
                        issues.add(taskName + ": required flag --" + name + " is never passed");
                    }
                }
            });
        }

        Assert.assertTrue("Tasks do not match the Salesforce CLI:\n" + String.join("\n", issues), issues.isEmpty());
    }

    /** Builds the command lines of a task: its baseline, each value of each attribute, and each nested element. */
    private List<Run> runs(final String taskName, final Class<?> taskClass, final Set<String> issues) throws ReflectiveOperationException {
        final Map<String, String> baseline = BASELINES.getOrDefault(taskName, Collections.emptyMap());
        final Set<String> common = IntrospectionHelper.getHelper(SfTask.class).getAttributeMap().keySet();
        final Set<String> commonElements = IntrospectionHelper.getHelper(SfTask.class).getNestedElementMap().keySet();
        final IntrospectionHelper helper = IntrospectionHelper.getHelper(taskClass);

        final List<Run> ret = new ArrayList<>();
        addRun(ret, issues, taskName, "baseline", taskClass, baseline, null, null, 0);
        for (final String attribute : new TreeSet<>(helper.getAttributeMap().keySet())) {
            if (!common.contains(attribute) && !baseline.containsKey(attribute)) {
                for (final String value : sampleValues(helper.getAttributeType(attribute))) {
                    addRun(ret, issues, taskName, attribute + "=" + value, taskClass, baseline, attribute, value, 0);
                }
            }
        }
        for (final String element : new TreeSet<>(helper.getNestedElementMap().keySet())) {
            if (!commonElements.contains(element)) {
                addRun(ret, issues, taskName, "<" + element + ">", taskClass, baseline, element, null, 1);
                addRun(ret, issues, taskName, "<" + element + "> x2", taskClass, baseline, element, null, ITEMS.length);
            }
        }
        return ret;
    }

    /**
     * Configures a new task with the baseline, plus either an attribute (when
     * value is set) or occurrences of a nested element, and builds its
     * command line the way {@link SfTask#execute()} does.
     *
     * <p>A task may refuse several occurrences of a nested element, when the
     * matching flag only accepts a single value.</p>
     */
    private void addRun(final List<Run> runs, final Set<String> issues, final String taskName, final String description, final Class<?> taskClass, final Map<String, String> baseline, final String name, final String value, final int occurrences) throws ReflectiveOperationException {
        final Project project = new Project();
        project.setBaseDir(folder.getRoot());
        project.addReference(REFERENCE_ID, new org.apache.tools.ant.types.Path(project, ITEMS[0]));
        final SfTask task = (SfTask) taskClass.getDeclaredConstructor().newInstance();
        task.setProject(project);
        task.setTaskName(taskName);
        final IntrospectionHelper helper = IntrospectionHelper.getHelper(project, taskClass);

        try {
            for (final Map.Entry<String, String> setting : baseline.entrySet()) {
                helper.setAttribute(project, task, setting.getKey(), setting.getValue());
            }
            if (name != null && value != null) {
                helper.setAttribute(project, task, name, value);
            } else if (name != null) {
                for (int i = 0; i < occurrences; i++) {
                    addElement(project, helper, task, name, ITEMS[i]);
                }
            }

            task.prepareContext();
            task.checkConfiguration();
            final List<String> command = Arrays.asList(task.getCommand());
            task.createArguments();
            runs.add(new Run(description, command, Arrays.asList(task.getCommandline().getArguments())));
        } catch (BuildException ex) {
            if (occurrences < 2) {
                issues.add(taskName + " (" + description + "): could not build the command line: " + ex.getMessage());
            }
        }
    }

    /** Adds a nested element, filled with whatever its type accepts. */
    private void addElement(final Project project, final IntrospectionHelper helper, final Object parent, final String name, final String item) {
        final IntrospectionHelper.Creator creator = helper.getElementCreator(project, "", parent, name, null);
        final Object element = creator.create();
        final IntrospectionHelper elementHelper = IntrospectionHelper.getHelper(project, element.getClass());
        final Map<String, String> settings = Map.of(
                "name", item,
                "value", item,
                "path", item,
                "dir", folder.getRoot().getAbsolutePath(),
                "includes", item + ".json",
                "files", item + ".json"
        );
        final Set<String> attributes = elementHelper.getAttributeMap().keySet();
        boolean configured = false;
        for (final Map.Entry<String, String> setting : settings.entrySet()) {
            if (attributes.contains(setting.getKey())) {
                elementHelper.setAttribute(project, element, setting.getKey(), setting.getValue());
                configured = true;
            }
        }
        if (!configured && elementHelper.supportsCharacters()) {
            elementHelper.addText(project, element, item);
        }
        creator.store();
    }

    /** Checks a command line against the definition of its command. */
    private static void checkRun(final String taskName, final Run run, final JSONObject command, final Set<String> issues, final Set<String> used) {
        final JSONObject flags = command.getJSONObject("flags");
        final List<Occurrence> occurrences = new ArrayList<>();
        final List<String> positionals = new ArrayList<>();
        for (int i = 0; i < run.arguments.size(); i++) {
            final String argument = run.arguments.get(i);
            if (!argument.startsWith("-") || argument.length() == 1) {
                positionals.add(argument);
                continue;
            }
            final String flag = argument.replaceFirst("^--?", "");
            final JSONObject definition = flagDefinition(flags, flag);
            final boolean hasValue = definition == null
                    ? i + 1 < run.arguments.size() && !run.arguments.get(i + 1).startsWith("-")
                    : !"boolean".equals(definition.optString("type"));
            occurrences.add(new Occurrence(flag, hasValue && i + 1 < run.arguments.size() ? run.arguments.get(++i) : null));
        }

        final String prefix = taskName + ": ";
        final Map<String, Integer> counts = new HashMap<>();
        for (final Occurrence o : occurrences) {
            final JSONObject definition = flagDefinition(flags, o.flag);
            if (definition == null) {
                issues.add(prefix + "--" + o.flag + " " + describeMissingFlag(flags, o.flag));
                continue;
            }
            final String name = definition.getString("name");
            used.add(name);
            counts.merge(name, 1, Integer::sum);
            if (definition.has("deprecated") && !Boolean.FALSE.equals(definition.get("deprecated"))) {
                issues.add(prefix + "--" + name + " is deprecated");
            }
            if (definition.optBoolean("hidden")) {
                issues.add(prefix + "--" + name + " is hidden");
            }
            final JSONArray options = definition.optJSONArray("options");
            if (options != null && o.value != null && !options.toList().contains(o.value)) {
                issues.add(prefix + "--" + name + " does not accept \"" + o.value + "\" (accepted values: " + options.join(", ").replace("\"", "") + ")");
            }
            if (o.value != null && COMMA_JOINED_ITEMS.matcher(o.value).find()) {
                final boolean splitsOnCommas = definition.optBoolean("multiple") && ",".equals(definition.optString("delimiter", null));
                if (!splitsOnCommas) {
                    issues.add(prefix + "--" + name + " is given several values joined in one argument (" + run.description + ") but the CLI " + (definition.optBoolean("multiple") ? "expects the flag to be repeated" : "accepts a single value"));
                }
            }
        }
        counts.forEach((name, count) -> {
            if (count > 1 && !flags.getJSONObject(name).optBoolean("multiple")) {
                issues.add(prefix + "--" + name + " is passed several times (" + run.description + ") but the CLI accepts a single value");
            }
        });
        if (!positionals.isEmpty() && command.optBoolean("strict", true)) {
            issues.add(prefix + "unexpected arguments " + positionals + " (" + run.description + ")");
        }
    }

    /** The definition of a flag given by its name, its short name or its negation (--no-...). */
    private static JSONObject flagDefinition(final JSONObject flags, final String flag) {
        if (flags.has(flag)) {
            return withName(flags.getJSONObject(flag), flag);
        }
        for (final String name : flags.keySet()) {
            if (flag.equals(flags.getJSONObject(name).optString("char", null))) {
                return withName(flags.getJSONObject(name), name);
            }
        }
        if (flag.startsWith("no-") && flags.has(flag.substring(3)) && flags.getJSONObject(flag.substring(3)).optBoolean("allowNo")) {
            return withName(flags.getJSONObject(flag.substring(3)), flag.substring(3));
        }
        return null;
    }

    private static JSONObject withName(final JSONObject definition, final String name) {
        if (!definition.has("name")) {
            definition.put("name", name);
        }
        return definition;
    }

    private static String describeMissingFlag(final JSONObject flags, final String flag) {
        for (final String name : flags.keySet()) {
            final JSONArray a = flags.getJSONObject(name).optJSONArray("aliases");
            if (a != null && a.toList().contains(flag)) {
                return "is only " + (flags.getJSONObject(name).optBoolean("deprecateAliases") ? "a deprecated" : "an") + " alias of --" + name;
            }
        }
        return "does not exist";
    }

    /** Values to try for an attribute of the given type. */
    @SuppressWarnings("unchecked")
    private static List<String> sampleValues(final Class<?> type) throws ReflectiveOperationException {
        final List<String> ret = new ArrayList<>();
        if (type.isEnum()) {
            for (final Enum<?> e : ((Class<? extends Enum<?>>) type).getEnumConstants()) {
                ret.add(e.name());
            }
        } else if (EnumeratedAttribute.class.isAssignableFrom(type)) {
            ret.addAll(Arrays.asList(((EnumeratedAttribute) type.getDeclaredConstructor().newInstance()).getValues()));
        } else if (type == boolean.class || type == Boolean.class) {
            ret.add("true");
        } else if (type == int.class || type == Integer.class || type == long.class || type == Long.class) {
            ret.add("1");
        } else if (type == Reference.class) {
            ret.add(REFERENCE_ID);
        } else {
            ret.add(ITEMS[0]);
        }
        return ret;
    }

    /** The commands of the CLI and of every plugin bundled with it, by id. */
    private static Map<String, JSONObject> loadCommands(final Path sfHome) throws IOException {
        final Map<String, JSONObject> ret = new HashMap<>();
        final JSONObject pkg = new JSONObject(Files.readString(sfHome.resolve("package.json")));
        final List<Path> roots = new ArrayList<>();
        roots.add(sfHome);
        final JSONArray plugins = pkg.getJSONObject("oclif").getJSONArray("plugins");
        for (int i = 0; i < plugins.length(); i++) {
            roots.add(sfHome.resolve("node_modules").resolve(plugins.getString(i)));
        }
        for (final Path root : roots) {
            final Path manifest = root.resolve("oclif.manifest.json");
            if (Files.exists(manifest)) {
                final JSONObject c = new JSONObject(Files.readString(manifest)).getJSONObject("commands");
                for (final String id : c.keySet()) {
                    ret.put(id, c.getJSONObject(id));
                }
            }
        }
        return ret;
    }
}
