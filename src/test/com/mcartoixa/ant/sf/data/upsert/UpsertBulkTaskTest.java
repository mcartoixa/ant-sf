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
package com.mcartoixa.ant.sf.data.upsert;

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
public class UpsertBulkTaskTest {

    @Rule
    public final BuildFileRule buildRule = new BuildFileRule();

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    public UpsertBulkTaskTest() {
    }

    @Before
    public void setUp() {
        buildRule.configureProject("src/test/com/mcartoixa/ant/sf/data/upsert/bulk.xml", Project.MSG_DEBUG);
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
    public void executeShouldTraceFailedResult() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain 'MALFORMED_ID:Id in upsert is not valid:--'", buildRule.getLog().contains("MALFORMED_ID:Id in upsert is not valid:--"));
    }

    @Test
    public void executeShouldSetReferencesProperties() {
        buildRule.executeTarget("execute-references");
        Assert.assertEquals("References properties should be set", "00000000000000000B", buildRule.getProject().getProperty("execute.references.accountref0"));
    }

    @Test
    public void executeShouldLogProcessedRecords() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Log should contain the number of processed records", buildRule.getLog().contains("Account records processed: 2"));
    }

    @Test
    public void executeFailureShouldFailWithFailedRecords() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("1 Account record(s) failed");
        buildRule.executeTarget("execute-failure");
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldSetStatusProperty() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertEquals("Status property should be set", "1", buildRule.getProject().getProperty("execute.status"));
    }

    @Test
    public void executeFailureShouldLogFailedRecords() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the error of the failed record", buildRule.getLog().contains("REQUIRED_FIELD_MISSING:Required fields are missing: [Name]:Name --"));
    }

    @Test
    public void executeFailureShouldLogWarnings() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertTrue("Log should contain the warning", buildRule.getLog().contains("Record failures will not be included in JSON output after March 2025"));
    }

    @Test
    public void executeQuietShouldHaveNoOutput() {
        buildRule.executeTarget("execute-quiet");
        Assert.assertTrue("Log should be empty", buildRule.getLog().isEmpty());
    }
}
