/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.commons.csv;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringReader;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class CSVHeaderSchemaTest {

    @Test
    void testSchemaIsSerializableForCSVFormatCompatibility() {
        assertTrue(Serializable.class.isAssignableFrom(CSVHeaderSchema.class));
    }

    @Test
    void testSchemasWithEqualValuesAreEqual() {
        assertEquals(new CSVHeaderSchema(Arrays.asList("Last Name"), false, true),
                new CSVHeaderSchema(Arrays.asList("Last Name"), false, true));
    }

    @Test
    void testSchemaIsImmutableAndAttachedToFormat() {
        final List<String> headers = new ArrayList<>(Arrays.asList("Last Name", "First Name", "Department"));
        final CSVHeaderSchema schema = new CSVHeaderSchema(headers, false, true);
        headers.add("Ignored");

        assertEquals(Arrays.asList("Last Name", "First Name", "Department"), schema.getRequiredHeaders());
        assertThrows(UnsupportedOperationException.class, () -> schema.getRequiredHeaders().add("Ignored"));
        assertFalse(schema.getAllowUnknownHeaders());
        assertTrue(schema.getEnforceHeaderOrder());
        assertSame(schema, CSVFormat.EXCEL.builder().setHeaderSchema(schema).get().getHeaderSchema());
    }

    @Test
    void testMissingRequiredHeaderFailsDuringParserConstruction() {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), false, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setHeaderSchema(schema).get();

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> format.parse(new StringReader("Last Name,First Name\nDoe,Jane\n")));

        assertTrue(exception.getMessage().contains("Department"));
    }

    @Test
    void testExactCaseOrderedHeadersAreAcceptedWhenHeaderLookupIgnoresCase() throws Exception {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), false, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setIgnoreHeaderCase(true).setHeaderSchema(schema).get();

        try (CSVParser parser = format.parse(new StringReader("Last Name,First Name,Department\nDoe,Jane,Engineering\n"))) {
            assertEquals(1, parser.getRecords().size());
        }
    }

    @Test
    void testReorderedHeadersAreRejectedWhenHeaderLookupIgnoresCase() {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), false, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setIgnoreHeaderCase(true).setHeaderSchema(schema).get();

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> format.parse(new StringReader("First Name,Last Name,Department\nJane,Doe,Engineering\n")));

        assertTrue(exception.getMessage().toLowerCase().contains("order"));
    }

    @Test
    void testCaseVariantHeaderIsRejectedWhenHeaderLookupIgnoresCase() {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), false, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setIgnoreHeaderCase(true).setHeaderSchema(schema).get();

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> format.parse(new StringReader("last name,First Name,Department\nDoe,Jane,Engineering\n")));

        assertTrue(exception.getMessage().contains("Last Name"));
    }

    @Test
    void testReorderedDeclaredHeadersFailDuringParserConstructionWhenOrderIsEnforced() {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), false, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setHeaderSchema(schema).get();

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> format.parse(new StringReader("First Name,Last Name,Department\nJane,Doe,Engineering\n")));

        assertTrue(exception.getMessage().toLowerCase().contains("order"));
    }

    @Test
    void testReorderedDeclaredHeadersAreAcceptedWhenOrderIsNotEnforced() throws Exception {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), false, false);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setHeaderSchema(schema).get();

        try (CSVParser parser = format.parse(new StringReader("First Name,Last Name,Department\nJane,Doe,Engineering\n"))) {
            assertEquals(1, parser.getRecords().size());
        }
    }

    @Test
    void testOrderedKnownHeadersAreAcceptedWhenUnknownHeadersAreAllowed() throws Exception {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), true, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setHeaderSchema(schema).get();

        try (CSVParser parser = format.parse(new StringReader("Last Name,First Name,Department\nDoe,Jane,Engineering\n"))) {
            assertEquals(1, parser.getRecords().size());
        }
    }

    @Test
    void testReorderedDeclaredHeadersFailWhenUnknownHeadersAreAllowedAndOrderIsEnforced() {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), true, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setHeaderSchema(schema).get();

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> format.parse(new StringReader("First Name,Office,Last Name,Department\nJane,101,Doe,Engineering\n")));

        assertTrue(exception.getMessage().toLowerCase().contains("order"));
    }

    @Test
    void testUnknownHeadersMayBeInterspersedWhenDeclaredHeadersRetainTheirOrder() throws Exception {
        final CSVHeaderSchema schema = new CSVHeaderSchema(Arrays.asList("Last Name", "First Name", "Department"), true, true);
        final CSVFormat format = CSVFormat.EXCEL.builder().setHeader().setSkipHeaderRecord(true).setHeaderSchema(schema).get();

        try (CSVParser parser = format.parse(new StringReader("Last Name,Office,First Name,Department\nDoe,101,Jane,Engineering\n"))) {
            assertEquals(1, parser.getRecords().size());
        }
    }
}
