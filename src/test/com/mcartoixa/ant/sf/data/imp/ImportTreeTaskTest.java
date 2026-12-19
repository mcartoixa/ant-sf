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
package com.mcartoixa.ant.sf.data.imp;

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
public class ImportTreeTaskTest {

    @Rule
    public final BuildFileRule buildRule = new BuildFileRule();

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    public ImportTreeTaskTest() {
    }

    @Before
    public void setUp() {
        buildRule.configureProject("src/test/com/mcartoixa/ant/sf/data/imp/tree.xml", Project.MSG_DEBUG);
    }

    @Test
    public void executeShouldSetStatusProperty() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("Status property should be set", "0", buildRule.getProject().getProperty("execute.status"));
    }

    @Test
    public void executeShouldSetReferencesProperties() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("References properties should be set", "a063N000004OhI8QAK", buildRule.getProject().getProperty("execute.references.object__cref2"));
    }

    @Test
    public void executeShouldRunDataImportTreeCommand() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain data import tree command", buildRule.getFullLog().contains("'data'" + System.lineSeparator() + "'import'" + System.lineSeparator() + "'tree'" + System.lineSeparator()));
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
    public void executeShouldLogImportedRecords() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Log should contain the number of imported records", buildRule.getLog().contains("Records processed: 2"));
        Assert.assertTrue("Full log should contain the imported records", buildRule.getFullLog().contains("Object__cRef1 imported (a063N000004OhI7QAK)"));
    }

    @Test
    public void executeFailureShouldFailWithCommandMessage() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("Data Import failed");
        buildRule.executeTarget("execute-failure");
    }

    @Test
    public void executeFailureShouldLogRecordErrors() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        final String log = buildRule.getLog();
        Assert.assertTrue("Log should contain the error of the first record", log.contains("Object__cRef1 not imported: Required fields are missing: [Name__c]"));
        Assert.assertTrue("Log should contain the error of the second record", log.contains("Object__cRef2 not imported: Amount: value not of required type: ten"));
    }

    @Test
    public void executeQuietShouldHaveNoOutput() {
        buildRule.executeTarget("execute-quiet");
        Assert.assertTrue("Log should be empty", buildRule.getLog().isEmpty());
    }
}
