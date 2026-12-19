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
import org.json.JSONObject;
import org.junit.Assert;
import org.junit.Test;

public class JsonOutputStreamTest {

    private static final String NON_ASCII_VALUE = "\u00c9lise \u00fc \u20ac";

    private static final class CapturingParser implements ISfJsonParser {

        private JSONObject json;
        private final List<String> messages = new ArrayList<>();
        private final List<Integer> levels = new ArrayList<>();

        @Override
        public void parse(final JSONObject json) {
            this.json = json;
        }

        @Override
        public void log(final String message, final int level) {
            this.messages.add(message);
            this.levels.add(level);
        }

        @Override
        public void setErrorMessage(final String message) {
        }
    }

    @Test
    public void closeShouldDecodeOutputAsUtf8() throws IOException {
        final CapturingParser parser = new CapturingParser();
        final JsonOutputStream stream = new JsonOutputStream(parser);
        stream.write(("{\"result\":{\"name\":\"" + NON_ASCII_VALUE + "\"}}").getBytes(StandardCharsets.UTF_8));
        stream.close();

        Assert.assertNotNull("Output should be parsed", parser.json);
        Assert.assertEquals("Non-ASCII characters should be decoded as UTF-8", NON_ASCII_VALUE, parser.json.getJSONObject("result").getString("name"));
    }

    @Test
    public void closeWithInvalidJsonShouldLogWarningAndOutput() throws IOException {
        final CapturingParser parser = new CapturingParser();
        final JsonOutputStream stream = new JsonOutputStream(parser);
        stream.write("Not JSON".getBytes(StandardCharsets.UTF_8));
        stream.close();

        Assert.assertNull("Output should not be parsed", parser.json);
        Assert.assertEquals("A warning and the output should be logged", 2, parser.messages.size());
        Assert.assertEquals("The parsing error should be logged as a warning", Integer.valueOf(Project.MSG_WARN), parser.levels.get(0));
        Assert.assertEquals("The output should be logged", "Not JSON", parser.messages.get(1));
        Assert.assertEquals("The output should be logged in verbose mode", Integer.valueOf(Project.MSG_VERBOSE), parser.levels.get(1));
    }

    @Test
    public void closeWithoutOutputShouldNotParse() throws IOException {
        final CapturingParser parser = new CapturingParser();
        final JsonOutputStream stream = new JsonOutputStream(parser);
        stream.close();

        Assert.assertNull("Output should not be parsed", parser.json);
        Assert.assertTrue("Nothing should be logged", parser.messages.isEmpty());
    }
}
