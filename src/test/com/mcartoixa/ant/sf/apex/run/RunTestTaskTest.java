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
package com.mcartoixa.ant.sf.apex.run;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.BuildFileRule;
import org.apache.tools.ant.Project;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.rules.TemporaryFolder;

/**
 *
 * @author Mathieu Cartoixa
 */
public class RunTestTaskTest {

    @Rule
    public final BuildFileRule buildRule = new BuildFileRule();

    @Rule
    public ExpectedException thrown = ExpectedException.none();

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    public RunTestTaskTest() {
    }

    @Before
    public void setUp() throws IOException {
        buildRule.configureProject("src/test/com/mcartoixa/ant/sf/apex/run/test.xml", Project.MSG_DEBUG);
        buildRule.getProject().setProperty("execute.tofile", new File(folder.getRoot(), "TEST-apex.xml").getAbsolutePath());
        buildRule.getProject().setProperty("execute.reportdir", folder.newFolder("report").getAbsolutePath());
    }

    @Test
    public void executeShouldRunApexRunTestCommand() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain apex run test command", buildRule.getFullLog().contains("'apex'" + System.lineSeparator() + "'run'" + System.lineSeparator() + "'test'" + System.lineSeparator()));
    }

    @Test
    public void executeShouldSetStatusProperty() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("Status property should be set", "0", buildRule.getProject().getProperty("execute.status"));
    }

    @Test
    public void executeShouldSetResultProperties() {
        buildRule.executeTarget("execute");
        Assert.assertEquals("Result properties should be set", "707AW00000ABCDE", buildRule.getProject().getProperty("execute.result.summary.testrunid"));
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
    public void executeShouldAddTestLevelArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --test-level argument", buildRule.getFullLog().contains("'--test-level'" + System.lineSeparator() + "'RunSpecifiedTests'"));
    }

    @Test
    public void executeShouldAddSynchronousArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --synchronous argument", buildRule.getFullLog().contains("'--synchronous'"));
    }

    @Test
    public void executeShouldAddWaitArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --wait argument", buildRule.getFullLog().contains("'--wait'" + System.lineSeparator() + "'10'"));
    }

    @Test
    public void executeShouldAddOutputDirArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --output-dir argument", buildRule.getFullLog().contains("'--output-dir'" + System.lineSeparator() + "'" + buildRule.getProject().resolveFile("results").getAbsolutePath() + "'"));
    }

    @Test
    public void executeShouldAddJunitResultFormatArguments() {
        buildRule.executeTarget("execute");
        final String log = buildRule.getFullLog();
        Assert.assertTrue("Full log should contain --code-coverage argument", log.contains("'--code-coverage'"));
        Assert.assertTrue("Full log should contain --result-format argument", log.contains("'--result-format'" + System.lineSeparator() + "'junit'"));
    }

    @Test
    public void executeShouldAddClassNamesArgument() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Full log should contain --class-names argument", buildRule.getFullLog().contains("'--class-names'" + System.lineSeparator() + "'AntSfUtilTest,AntSfStatusTest'"));
    }

    @Test
    public void executeShouldAddSuiteNamesArgument() {
        buildRule.executeTarget("execute-suites");
        Assert.assertTrue("Full log should contain --suite-names argument", buildRule.getFullLog().contains("'--suite-names'" + System.lineSeparator() + "'AntSfSuite,AntSfOtherSuite'"));
    }

    @Test
    public void executeShouldRepeatTestsArgument() {
        buildRule.executeTarget("execute-tests");
        final String log = buildRule.getFullLog();
        Assert.assertTrue("Full log should contain a --tests argument for the first test", log.contains("'--tests'" + System.lineSeparator() + "'AntSfUtilTest.testStatus'"));
        Assert.assertTrue("Full log should contain a --tests argument for the second test", log.contains("'--tests'" + System.lineSeparator() + "'AntSfStatusTest.testStatus'"));
    }

    @Test
    public void executeWithClassesAndSuitesShouldFail() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("The class and suite nested elements are mutually exclusive.");
        buildRule.executeTarget("execute-classes-and-suites");
    }

    @Test
    public void executeWithoutToDirShouldUseTemporaryDirectory() throws IOException {
        buildRule.executeTarget("execute-without-todir");
        final Matcher matcher = Pattern.compile("'--output-dir'" + Pattern.quote(System.lineSeparator()) + "'([^']*)'").matcher(buildRule.getFullLog());
        Assert.assertTrue("Full log should contain --output-dir argument", matcher.find());
        final File outputDir = new File(matcher.group(1));
        try {
            Assert.assertEquals("Output directory should be in the temporary directory", new File(System.getProperty("java.io.tmpdir")).getCanonicalFile(), outputDir.getParentFile().getCanonicalFile());
            Assert.assertTrue("Output directory should be named after the test results", outputDir.getName().startsWith("test-result-"));
            Assert.assertTrue("Output directory should be created", outputDir.isDirectory());
        } finally {
            Files.deleteIfExists(outputDir.toPath());
        }
    }

    @Test
    public void executeShouldLogTestRunId() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Log should contain the test run id", buildRule.getLog().contains("Test run 707AW00000ABCDE was launched"));
    }

    @Test
    public void executeShouldLogSummary() {
        buildRule.executeTarget("execute");
        final String log = buildRule.getLog();
        Assert.assertTrue("Log should contain the tests summary", log.contains("Tests run: 1, Failures: 0, Skipped: 0, Time elapsed: 35 ms"));
        Assert.assertTrue("Log should contain the code coverage", log.contains("Code coverage: 88%"));
    }

    @Test
    public void executeShouldCopyJunitResultsToFile() throws IOException {
        buildRule.executeTarget("execute");
        final File toFile = new File(buildRule.getProject().getProperty("execute.tofile"));
        Assert.assertTrue("JUnit results should be copied", toFile.isFile());
        Assert.assertTrue("JUnit results should be copied", new String(Files.readAllBytes(toFile.toPath()), StandardCharsets.UTF_8).contains("<property name=\"testRunId\" value=\"707AW00000ABCDE\"/>"));
    }

    @Test
    public void executeShouldCreateReport() {
        buildRule.executeTarget("execute");
        Assert.assertTrue("Report should be created", new File(buildRule.getProject().getProperty("execute.reportdir"), "junit-noframes.html").isFile());
    }

    @Test
    public void executeFailureShouldFail() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("Some tests failed; see above for details.");
        buildRule.executeTarget("execute-failure");
    }

    @Test
    public void executeFailureWithoutFailOnErrorShouldSetStatusProperty() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertEquals("Status property should be set", "100", buildRule.getProject().getProperty("execute.status"));
    }

    @Test
    public void executeFailureShouldLogFailedTests() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        final String log = buildRule.getLog();
        Assert.assertTrue("Log should contain the failed test", log.contains("Testcase: AntSfUtilTest.testName:\tFAILED"));
        Assert.assertTrue("Log should contain the failure message", log.contains("System.AssertException: Assertion Failed: Expected: Ant, Actual: null"));
        Assert.assertTrue("Log should contain the failure stack trace", log.contains("\tat Class.AntSfUtilTest.testName: line 18, column 1"));
    }

    @Test
    public void executeFailureShouldLogTestsThatFailedToCompile() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        final String log = buildRule.getLog();
        Assert.assertTrue("Log should contain the test that failed to compile", log.contains("Testcase: AntSfStatusTest.testStatus:\tFAILED"));
        Assert.assertTrue("Log should contain the compilation message", log.contains("Class AntSfStatus : Variable does not exist: status"));
    }

    @Test
    public void executeFailureShouldNotLogPassedTests() {
        buildRule.executeTarget("execute-failure-nofailonerror");
        Assert.assertFalse("Log should not contain the passed test", buildRule.getLog().contains("AntSfUtilTest.testStatus"));
    }

    @Test
    public void executeFailureWithMissingToDirShouldFail() {
        thrown.expect(BuildException.class);
        thrown.expectMessage("Some tests failed; see above for details.");
        buildRule.executeTarget("execute-failure-missing-todir");
    }

    @Test
    public void executeQuietShouldHaveNoOutput() {
        buildRule.executeTarget("execute-quiet");
        Assert.assertTrue("Log should be empty", buildRule.getLog().isEmpty());
    }
}
