/*
 * Copyright 2024 mcartoixa.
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

/**
 *
 * @author mcartoixa
 */
import java.io.File;
import java.io.IOException;
import java.util.Locale;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.Task;
import org.apache.tools.ant.taskdefs.Execute;
import org.apache.tools.ant.taskdefs.condition.Os;
import org.apache.tools.ant.types.Commandline;
import org.json.JSONArray;
import org.json.JSONObject;

public abstract class SfTask extends Task {

    public class JsonParser implements ISfJsonParser {

        protected JsonParser() {
        }

        @Override
        public void log(final String message, final int level) {
            if (message != null && !message.isEmpty()) {
                int l = level;
                if (SfTask.this.getQuiet() && level < Project.MSG_VERBOSE) {
                    l = Project.MSG_VERBOSE;
                }
                SfTask.this.log(message, l);
            }
        }

        @Override
        public void parse(final JSONObject json) {
            if (json != null) {
                if (SfTask.this.getJsonProperty() != null && !SfTask.this.getJsonProperty().isEmpty()) {
                    SfTask.this.getProject().setNewProperty(SfTask.this.getJsonProperty(), json.toString());
                }
                this.log("JSON received: " + json.toString(), Project.MSG_DEBUG);

                doParse(json);
            }
        }

        @Override
        public void setErrorMessage(final String message) {
            if (SfTask.this.getFailOnError() && !SfTask.this.hasErrorMessage()) {
                SfTask.this.setErrorMessage(message.trim());
            }
        }

        @SuppressWarnings("PMD.NPathComplexity")
        protected void doParse(final JSONObject json) {
            final int status = json.optInt("status");
            if (SfTask.this.getStatusProperty() != null && !SfTask.this.getStatusProperty().isEmpty()) {
                SfTask.this.getProject().setNewProperty(SfTask.this.getStatusProperty(), Integer.toString(status));
            }

            // Result can either be an array or an object, depending on what the developer had for breakfast in the morning is my guess
            final JSONObject result = json.optJSONObject("result");
            if (result == null) {
                final JSONArray results = json.optJSONArray("result");
                if (results != null) {
                    String property = SfTask.this.getResultProperty();
                    if (property == null) {
                        property = "";
                    }
                    parseJsonArray(property, results);
                }
            } else {
                String property = SfTask.this.getResultProperty();
                if (property == null) {
                    property = "";
                }
                parseJsonObject(property, result);
            }

            final JSONArray warnings = json.optJSONArray("warnings");
            if (warnings != null) {
                for (int i = 0; i < warnings.length(); i++) {
                    // Warnings can either be strings or structured messages
                    final JSONObject w = warnings.optJSONObject(i);
                    if (w == null) {
                        this.logMessage(warnings.optString(i), null, Project.MSG_WARN);
                    } else {
                        this.logMessage(w.optString("message"), w.optJSONArray("actions"), Project.MSG_WARN);
                    }
                }
            }

            final String message = json.optString("message");
            this.logMessage(message, json.optJSONArray("actions"), status > 0 ? Project.MSG_ERR : Project.MSG_INFO);
            if (!message.isEmpty() && status > 0 && SfTask.this.getFailOnError()) {
                SfTask.this.setErrorMessage(message);
            }
        }

        private void logMessage(final String message, final JSONArray actions, final int level) {
            if (message != null && !message.isEmpty()) {
                this.log(message, level);
            }
            if (actions != null) {
                for (int i = 0; i < actions.length(); i++) {
                    this.log(actions.optString(i), level);
                }
            }
        }

        protected void handleValue(final String property, final String key, final String value) {
            if (SfTask.this.getResultProperty() != null && !SfTask.this.getResultProperty().isEmpty()) {
                SfTask.this.getProject().setNewProperty(property + "." + key, value);
            }
        }

        protected void parseJsonValue(final String property, final String key, final Object value) {
            if (value instanceof JSONObject) {
                parseJsonObject(property + "." + key, (JSONObject) value);
            } else if (value instanceof JSONArray) {
                final JSONArray array = (JSONArray) value;
                parseJsonArray(property + "." + key, array);
            } else {
                handleValue(property, key, value.toString());
            }
        }

        protected void parseJsonArray(final String property, final JSONArray array) {
            for (int i = 0; i < array.length(); i++) {
                parseJsonValue(property, Integer.toString(i), array.get(i));
            }
        }

        protected void parseJsonObject(final String property, final JSONObject object) {
            object.keySet().forEach((key) -> {
                parseJsonValue(property, key.toLowerCase(Locale.ROOT), object.get(key));
            });
        }
    }

    protected SfTask() {
        super();
    }

    @SuppressWarnings("PMD.AvoidUncheckedExceptionsInSignatures")
    @Override
    public void execute() throws BuildException {
        this.prepareContext();
        this.checkConfiguration();

        final String[] command = getCommand();
        for (int i = command.length - 1; i >= 0; i--) {
            this.getCommandline().createArgument(true).setValue(command[i]);
        }
        this.createArguments();

        try {
            final Project p = getProject();
            final Execute exe = new Execute(new SfOutputParser(getParser()));
            exe.setAntRun(p);
            exe.setEnvironment(new String[]{"SF_AUTOUPDATE_DISABLE=true", "SF_CONTAINER_MODE=true", "SF_SKIP_NEW_VERSION_CHECK=true"});
            exe.setWorkingDirectory(p.getBaseDir());
            exe.setCommandline(this.getCommandline().getCommandline());
            if (this.getExecutable().endsWith(".cmd")) {
                exe.setVMLauncher(false);
            }
            final int r = exe.execute();

            this.onExecuted(r);

            if (this.getFailOnError() && Execute.isFailure(r) || this.hasErrorMessage()) {
                String message = this.getErrorMessage();
                if (message == null || message.isEmpty()) {
                    message = cmd.getExecutable() + " returned " + r;
                }
                throw new BuildException(message, getLocation());
            }
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    }

    public void setExecutable(final String executable) {
        this.getCommandline().setExecutable(executable);
    }

    /**
     * If false, note errors but continue.
     *
     * @param failonerror true or false
     */
    public void setFailOnError(final boolean failonerror) {
        this.failonerror = failonerror;
    }

    /**
     * @param quiet "true" or "on"
     */
    public void setQuiet(final boolean quiet) {
        this.quiet = quiet;
        if (quiet) {
            this.failonerror = false;
        }
    }

    public void setJsonProperty(final String jsonProperty) {
        this.jsonProperty = jsonProperty;
    }

    public void setResultProperty(final String resultProperty) {
        this.resultProperty = resultProperty;
    }

    public void setStatusProperty(final String statusProperty) {
        this.statusProperty = statusProperty;
    }

    protected void checkConfiguration() {
        if (this.getExecutable() == null) {
            this.setExecutable("sf");
            if (IS_DOS) {
                final String path = System.getenv("PATH");
                final String pathSeparator = System.getProperty("path.separator");

                for (final String pathElement : path.split(pathSeparator)) {
                    final File command = new File(pathElement, "sf.cmd");
                    if (command.isFile()) {
                        this.setExecutable("sf.cmd");
                        break;
                    }
                    final File executable = new File(pathElement, "sf.exe");
                    if (executable.isFile()) {
                        this.setExecutable("sf.exe");
                        break;
                    }
                }
            }
        }
    }

    protected void createArguments() {
        this.getCommandline().createArgument().setValue("--json");
    }

    @SuppressWarnings("PMD.EmptyMethodInAbstractClassShouldBeAbstract")
    protected void prepareContext() {
    }

    protected abstract String[] getCommand();

    protected Commandline getCommandline() {
        return this.cmd;
    }

    protected String getErrorMessage() {
        return this.errorMessage;
    }

    protected boolean getFailOnError() {
        return this.failonerror;
    }

    protected ISfJsonParser getParser() {
        return new JsonParser();
    }

    protected boolean getQuiet() {
        return this.quiet;
    }

    protected boolean hasErrorMessage() {
        return this.errorMessage != null && !this.errorMessage.isEmpty();
    }

    @SuppressWarnings("PMD.EmptyMethodInAbstractClassShouldBeAbstract")
    protected void onExecuted(final int result) {
    }

    protected void setErrorMessage(final String message) {
        this.errorMessage = message;
    }

    /* default */ String getExecutable() {
        return this.getCommandline().getExecutable();
    }

    /* default */ String getJsonProperty() {
        return this.jsonProperty;
    }

    /* default */ String getResultProperty() {
        return this.resultProperty;
    }

    /* default */ String getStatusProperty() {
        return this.statusProperty;
    }

    private final transient Commandline cmd = new Commandline();
    private transient String errorMessage;
    private transient boolean failonerror = true;
    private transient boolean quiet = false;
    private transient String jsonProperty;
    private transient String resultProperty;
    private transient String statusProperty;

    private static final boolean IS_DOS = Os.isFamily("dos");
}
