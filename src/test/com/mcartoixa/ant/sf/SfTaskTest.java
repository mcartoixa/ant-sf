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

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.BuildFileRule;
import org.apache.tools.ant.Project;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;

/**
 * Tests the behaviour shared by all the tasks, through the org-display task.
 *
 * @author Mathieu Cartoixa
 */
public class SfTaskTest {

    @Rule
    public final BuildFileRule buildRule = new BuildFileRule();

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    public SfTaskTest() {
    }

    @Before
    public void setUp() {
        buildRule.configureProject("src/test/com/mcartoixa/ant/sf/sf.xml", Project.MSG_DEBUG);
    }

    @Test
    public void executeShouldSetJsonProperty() {
        buildRule.executeTarget("execute-json");
        final String json = buildRule.getProject().getProperty("execute.json");
        Assert.assertNotNull("JSON property should be set", json);
        Assert.assertTrue("JSON property should contain the output of the command", json.contains("\"username\":\"test@ant-sf.org\""));
    }

    @Test
    public void executeShouldSetEnvironmentVariables() {
        buildRule.executeTarget("execute-environment");
        final String json = buildRule.getProject().getProperty("execute.json");
        Assert.assertNotNull("JSON property should be set", json);
        Assert.assertTrue("Automatic updates should be disabled", json.contains("\"SF_AUTOUPDATE_DISABLE\":\"true\""));
        Assert.assertTrue("Container mode should be enabled", json.contains("\"SF_CONTAINER_MODE\":\"true\""));
        Assert.assertTrue("New version check should be skipped", json.contains("\"SF_SKIP_NEW_VERSION_CHECK\":\"true\""));
    }

    @Test
    public void executeFailureShouldFailWithCommandMessage() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("No authorization information found for unknownorg.");
        buildRule.executeTarget("execute-failure");
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldSetStatusProperty() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertEquals("Status property should be set", "1", buildRule.getProject().getProperty("execute.status"));
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldLogMessage() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the error message", buildRule.getLog().contains("No authorization information found for unknownorg."));
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldLogActions() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the error actions", buildRule.getLog().contains("It looks like you mistyped the username or alias. Did you mean \"testorganization\"?"));
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldLogWarnings() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the warning", buildRule.getLog().contains("The org list could not be refreshed."));
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldLogStructuredWarnings() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        final String log = buildRule.getLog();
        Assert.assertTrue("Log should contain the warning message", log.contains("The aliases file is outdated."));
        Assert.assertTrue("Log should contain the warning actions", log.contains("Run \"sf alias list\" to update it."));
    }

    @Test
    public void executeQuietFailureShouldHaveNoOutput() {
        buildRule.executeTarget("execute-failure-quiet");
        Assert.assertTrue("Log should be empty", buildRule.getLog().isEmpty());
    }
}
