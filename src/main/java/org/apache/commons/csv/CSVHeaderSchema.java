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

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * An immutable contract for CSV header names.
 */
public final class CSVHeaderSchema implements Serializable {

    private static final long serialVersionUID = 1L;

    private final boolean allowUnknownHeaders;
    private final boolean enforceHeaderOrder;
    private final List<String> requiredHeaders;

    /**
     * Creates a header schema.
     *
     * @param requiredHeaders the declared headers in their required order.
     * @param allowUnknownHeaders whether headers not declared by this schema are allowed.
     * @param enforceHeaderOrder whether declared headers must be in declaration order.
     */
    public CSVHeaderSchema(final List<String> requiredHeaders, final boolean allowUnknownHeaders, final boolean enforceHeaderOrder) {
        this.requiredHeaders = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(requiredHeaders, "requiredHeaders")));
        this.allowUnknownHeaders = allowUnknownHeaders;
        this.enforceHeaderOrder = enforceHeaderOrder;
    }

    /**
     * Gets whether headers not declared by this schema are allowed.
     *
     * @return whether unknown headers are allowed.
     */
    public boolean getAllowUnknownHeaders() {
        return allowUnknownHeaders;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof CSVHeaderSchema)) {
            return false;
        }
        final CSVHeaderSchema other = (CSVHeaderSchema) obj;
        return allowUnknownHeaders == other.allowUnknownHeaders && enforceHeaderOrder == other.enforceHeaderOrder
                && requiredHeaders.equals(other.requiredHeaders);
    }

    /**
     * Gets whether declared headers must occur in declaration order.
     *
     * @return whether declared header order is enforced.
     */
    public boolean getEnforceHeaderOrder() {
        return enforceHeaderOrder;
    }

    /**
     * Gets the declared headers in declaration order.
     *
     * @return the immutable declared-header list.
     */
    public List<String> getRequiredHeaders() {
        return requiredHeaders;
    }

    @Override
    public int hashCode() {
        return Objects.hash(requiredHeaders, Boolean.valueOf(allowUnknownHeaders), Boolean.valueOf(enforceHeaderOrder));
    }
}
