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
package com.mcartoixa.ant.sf.pkg;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.BuildFileRule;
import org.apache.tools.ant.Project;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;

/**
 *
 * @author Mathieu Cartoixa
 */
public class InstallTaskTest {

    @Rule
    public final BuildFileRule buildRule = new BuildFileRule();

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    public InstallTaskTest() {
    }

    @Before
    public void setUp() {
        buildRule.configureProject("src/test/com/mcartoixa/ant/sf/pkg/install.xml", Project.MSG_DEBUG);
    }

    @Test
    public void executeShouldRunPackageInstallCommand() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain package install command", buildRule.getFullLog().contains("'package'" + System.lineSeparator() + "'install'" + System.lineSeparator()));
    }

    @Test
    public void executeShouldSetStatusProperty() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("Status property should be set", "0", buildRule.getProject().getProperty("execute.status"));
    }

    @Test
    public void executeShouldSetResultProperties() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("Result properties should be set", "SUCCESS", buildRule.getProject().getProperty("execute.result.status"));
    }

    @Test
    public void executeShouldAddJsonArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --json argument", buildRule.getFullLog().contains("'--json'"));
    }

    @Test
    public void executeShouldAddTargetOrgArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --target-org argument", buildRule.getFullLog().contains("'--target-org'" + System.lineSeparator() + "'testorganization'"));
    }

    @Test
    public void executeShouldAddNoPromptArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --no-prompt argument", buildRule.getFullLog().contains("'--no-prompt'"));
    }

    @Test
    public void executeShouldAddPackageArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --package argument", buildRule.getFullLog().contains("'--package'" + System.lineSeparator() + "'Ant SF Utilities@1.2.0-1'"));
    }

    @Test
    public void executeShouldAddInstallationKeyArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --installation-key argument", buildRule.getFullLog().contains("'--installation-key'" + System.lineSeparator() + "'testkey'"));
    }

    @Test
    public void executeShouldAddPublishWaitArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --publish-wait argument", buildRule.getFullLog().contains("'--publish-wait'" + System.lineSeparator() + "'5'"));
    }

    @Test
    public void executeShouldAddWaitArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --wait argument", buildRule.getFullLog().contains("'--wait'" + System.lineSeparator() + "'10'"));
    }

    @Test
    public void executeShouldLogInstallation() {
        buildRule.executeTarget("execute");
        final String log = buildRule.getLog();
        Assert.assertTrue("Log should contain the installation start", log.contains("Package Ant SF Utilities@1.2.0-1 is being installed..."));
        Assert.assertTrue("Log should contain the installation success", log.contains("Package Ant SF Utilities@1.2.0-1 installation succeeded"));
    }

    @Test
    public void executeFailureShouldFailWithCommandMessage() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("Encountered errors installing the package!");
        buildRule.executeTarget("execute-failure");
    }

    @Test
    public void executeQuietShouldHaveNoOutput() {
        buildRule.executeTarget("execute-quiet");
        Assert.assertTrue("Log should be empty", buildRule.getLog().isEmpty());
    }
}
