/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.commons.csv.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Calculates bonus based on department and performance level bonus rules.
 */
public class BonusCalculator {

    private final Map<String, BigDecimal> bonusRateMap;

    public BonusCalculator(Map<String, BigDecimal> bonusRateMap) {
        this.bonusRateMap = bonusRateMap;
    }

    public BigDecimal calculate(BigDecimal basicSalary, String department, String performanceLevel) {
        String key = department + "|" + performanceLevel;
        BigDecimal rate = bonusRateMap.getOrDefault(key, BigDecimal.ZERO);
        return basicSalary.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
