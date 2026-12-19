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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.tools.ant.Project;
import org.junit.Assert;
import org.junit.Test;

public class ErrorOutputStreamTest {

    private static final class RecordingHandler implements ISfOutputHandler {

        private final List<String> messages = new ArrayList<>();
        private final List<Integer> levels = new ArrayList<>();
        private String errorMessage;

        @Override
        public void log(final String message, final int level) {
            this.messages.add(message);
            this.levels.add(level);
        }

        @Override
        public void setErrorMessage(final String message) {
            this.errorMessage = message;
        }
    }

    @Test
    public void closeShouldSetErrorMessageWithAllLines() throws IOException {
        final RecordingHandler handler = new RecordingHandler();
        final ErrorOutputStream stream = new ErrorOutputStream(handler);
        stream.write("First error line\nSecond error line\n".getBytes(StandardCharsets.UTF_8));
        stream.close();

        Assert.assertEquals("Error message should contain all the lines", "First error line\nSecond error line\n", handler.errorMessage);
    }

    @Test
    public void writeShouldLogEachLineInVerboseMode() throws IOException {
        final RecordingHandler handler = new RecordingHandler();
        final ErrorOutputStream stream = new ErrorOutputStream(handler);
        stream.write("First error line\nSecond error line\n".getBytes(StandardCharsets.UTF_8));
        stream.close();

        Assert.assertEquals("Each line should be logged", 2, handler.messages.size());
        Assert.assertEquals("First line should be logged", "First error line", handler.messages.get(0));
        Assert.assertEquals("Second line should be logged", "Second error line", handler.messages.get(1));
        Assert.assertEquals("Lines should be logged in verbose mode", Integer.valueOf(Project.MSG_VERBOSE), handler.levels.get(0));
        Assert.assertEquals("Lines should be logged in verbose mode", Integer.valueOf(Project.MSG_VERBOSE), handler.levels.get(1));
    }

    @Test
    public void closeWithoutOutputShouldNotSetErrorMessage() throws IOException {
        final RecordingHandler handler = new RecordingHandler();
        final ErrorOutputStream stream = new ErrorOutputStream(handler);
        stream.close();

        Assert.assertNull("Error message should not be set", handler.errorMessage);
        Assert.assertTrue("Nothing should be logged", handler.messages.isEmpty());
    }
}
