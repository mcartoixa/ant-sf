/*
 * Copyright 2024 Mathieu Cartoixa.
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
package com.mcartoixa.ant.sf.project.deploy;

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
public class StartTaskTest {

    @Rule
    public final BuildFileRule buildRule = new BuildFileRule();

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    public StartTaskTest() {
    }

    @Before
    public void setUp() {
        buildRule.configureProject("src/test/com/mcartoixa/ant/sf/project/deploy/start.xml", Project.MSG_DEBUG);
    }

    @Test
    public void executeShouldSetStatusProperty() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("Status property should be set", "0", buildRule.getProject().getProperty("execute.status"));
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
    public void executeShouldRepeatMetadataArgument() {
        buildRule.executeTarget("execute-lists");
        final String log = buildRule.getFullLog();
        Assert.assertTrue("Full log should contain a --metadata argument for the first metadata", log.contains("'--metadata'" + System.lineSeparator() + "'ApexClass:MyClass'"));
        Assert.assertTrue("Full log should contain a --metadata argument for the second metadata", log.contains("'--metadata'" + System.lineSeparator() + "'ApexClass:MyOtherClass'"));
    }

    @Test
    public void executeShouldRepeatSourcedirArgument() {
        buildRule.executeTarget("execute-lists");
        final String log = buildRule.getFullLog();
        Assert.assertTrue("Full log should contain a --source-dir argument for the first directory", log.contains("'--source-dir'" + System.lineSeparator() + "'" + buildRule.getProject().resolveFile("force-app").getAbsolutePath() + "'"));
        Assert.assertTrue("Full log should contain a --source-dir argument for the second directory", log.contains("'--source-dir'" + System.lineSeparator() + "'" + buildRule.getProject().resolveFile("other-app").getAbsolutePath() + "'"));
    }

    @Test
    public void executeShouldRepeatTestsArgument() {
        buildRule.executeTarget("execute-lists");
        final String log = buildRule.getFullLog();
        Assert.assertTrue("Full log should contain a --tests argument for the first test", log.contains("'--tests'" + System.lineSeparator() + "'MyClassTest'"));
        Assert.assertTrue("Full log should contain a --tests argument for the second test", log.contains("'--tests'" + System.lineSeparator() + "'MyOtherClassTest'"));
    }

    @Test
    public void executeWithSeveralMetadataDirsShouldFail() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("Only one metadata directory or zip file can be deployed");
        buildRule.executeTarget("execute-metadatadirs");
    }

    @Test
    public void executeFailureShouldFail() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("returned 1");
        buildRule.executeTarget("execute-failure");
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldSetStatusProperty() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertEquals("Status property should be set", "1", buildRule.getProject().getProperty("execute.status"));
    }

    @Test
    public void executeFailureShouldLogFailedComponentsWithLineNumber() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the failed component with its line number", buildRule.getLog().contains("AntSfUtil.cls:12: ApexClass Error: Variable does not exist: status (12:5)"));
    }

    @Test
    public void executeFailureShouldLogFailedComponentsWithoutLineNumber() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the failed component", buildRule.getLog().contains("Account-Account Layout.layout-meta.xml:0: Layout Error: In field: field - no CustomField named Account.Status__c found"));
    }

    @Test
    public void executeFailureShouldLogSummary() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the summary", buildRule.getLog().contains("Components deployed: 0, Failed: 2"));
    }

    @Test
    public void executeShouldLogChangedComponentsInVerboseMode() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain the changed components", buildRule.getFullLog().contains("Changed ApexClass AntSfUtil"));
    }

    @Test
    public void executeQuietShouldHaveNoOutput() {
        buildRule.executeTarget("execute-quiet");
        Assert.assertTrue("Log should be empty", buildRule.getLog().isEmpty());
    }
}
