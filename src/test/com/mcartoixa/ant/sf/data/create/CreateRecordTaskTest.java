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
package com.mcartoixa.ant.sf.data.create;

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
public class CreateRecordTaskTest {

    @Rule
    public final BuildFileRule buildRule = new BuildFileRule();

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    public CreateRecordTaskTest() {
    }

    @Before
    public void setUp() {
        buildRule.configureProject("src/test/com/mcartoixa/ant/sf/data/create/record.xml", Project.MSG_DEBUG);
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
    public void executeShouldAddTargetorgArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --target-org argument", buildRule.getFullLog().contains("'--target-org'" + System.lineSeparator() + "'testorganization'"));
    }

    @Test
    public void executeShouldAddValuesArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --values argument", buildRule.getFullLog().contains("'--values'"));
        Assert.assertTrue("Full log should contain FieldName=fieldValue argument value", buildRule.getFullLog().contains("'FieldName=\'fieldValue\''"));
    }

    @Test
    public void executeShouldSetReferenceProperty() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("Reference property should be set", "000000000000000000", buildRule.getProject().getProperty("execute.reference"));
    }

    @Test
    public void executeShouldLogCreatedRecord() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Log should contain the created record", buildRule.getLog().contains("Record 000000000000000000 created"));
    }

    @Test
    public void executeFailureShouldFailWithCommandMessage() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("Required fields are missing: [Name]");
        buildRule.executeTarget("execute-failure");
    }

    @Test
    public void executeFailureShouldOnlyLogCommandMessage() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        final String log = buildRule.getLog();
        Assert.assertTrue("Log should contain the error message", log.contains("Required fields are missing: [Name]"));
        Assert.assertFalse("Log should not contain JSON parsing errors", log.contains("JSONObject"));
    }

    @Test
    public void executeQuietShouldHaveNoOutput() {
        buildRule.executeTarget("execute-quiet");
        Assert.assertTrue("Log should be empty", buildRule.getLog().isEmpty());
    }
}
