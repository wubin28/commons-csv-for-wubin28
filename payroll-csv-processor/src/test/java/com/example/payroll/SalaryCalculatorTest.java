package com.example.payroll;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class SalaryCalculatorTest {

    private final SalaryCalculator calc = new SalaryCalculator();

    // --- Bonus ---

    @Test
    void testCalculateBonus_matchingRule() {
        Map<String, BigDecimal> rules = Map.of("Engineering|A", new BigDecimal("0.20"));
        BigDecimal bonus = calc.calculateBonus(new BigDecimal("10000.00"), "Engineering", "A", rules);
        assertThat(bonus).isEqualByComparingTo(new BigDecimal("2000.00"));
    }

    @Test
    void testCalculateBonus_noMatchingRule() {
        Map<String, BigDecimal> rules = Map.of("Engineering|A", new BigDecimal("0.20"));
        BigDecimal bonus = calc.calculateBonus(new BigDecimal("10000.00"), "Sales", "B", rules);
        assertThat(bonus).isEqualByComparingTo(BigDecimal.ZERO);
    }

    // --- Gross pay ---

    @Test
    void testCalculateGrossPay() {
        BigDecimal grossPay = calc.calculateGrossPay(new BigDecimal("10000.00"), new BigDecimal("2000.00"));
        assertThat(grossPay).isEqualByComparingTo(new BigDecimal("12000.00"));
    }

    // --- Income tax ---

    static Stream<Arguments> taxCases() {
        return Stream.of(
                // grossPay, expectedTax
                Arguments.of("5000.00", "0.00"),      // no tax (taxable=0)
                Arguments.of("5100.00", "3.00"),      // tier 1: 100*3%-0=3
                Arguments.of("8000.00", "90.00"),     // tier 1: 3000*3%-0=90
                Arguments.of("17000.00", "990.00"),   // tier 2: 12000*10%-210=990
                Arguments.of("30000.00", "3590.00"),  // tier 3: 25000*20%-1410=3590
                Arguments.of("40000.00", "6090.00"),  // tier 4: 35000*25%-2660=6090
                Arguments.of("60000.00", "12090.00"), // tier 5: 55000*30%-4410=12090
                Arguments.of("90000.00", "23090.00")  // tier 7: 85000*45%-15160=23090
        );
    }

    @ParameterizedTest
    @MethodSource("taxCases")
    void testCalculateIncomeTax(String grossPayStr, String expectedTaxStr) {
        BigDecimal tax = calc.calculateIncomeTax(new BigDecimal(grossPayStr));
        assertThat(tax).isEqualByComparingTo(new BigDecimal(expectedTaxStr));
    }

    // --- Net pay ---

    @Test
    void testCalculateNetPay() {
        BigDecimal netPay = calc.calculateNetPay(new BigDecimal("12000.00"), new BigDecimal("990.00"));
        assertThat(netPay).isEqualByComparingTo(new BigDecimal("11010.00"));
    }

    // --- End-to-end ---

    @Test
    void testFullCalculation_endToEnd() {
        Map<String, BigDecimal> rules = Map.of("Engineering|A", new BigDecimal("0.20"));
        BigDecimal baseSalary = new BigDecimal("10000.00");
        BigDecimal bonus = calc.calculateBonus(baseSalary, "Engineering", "A", rules);
        assertThat(bonus).isEqualByComparingTo(new BigDecimal("2000.00"));

        BigDecimal grossPay = calc.calculateGrossPay(baseSalary, bonus);
        assertThat(grossPay).isEqualByComparingTo(new BigDecimal("12000.00"));

        BigDecimal tax = calc.calculateIncomeTax(grossPay);
        // taxable = 7000, tier 2: 7000 * 10% - 210 = 490
        assertThat(tax).isEqualByComparingTo(new BigDecimal("490.00"));

        BigDecimal netPay = calc.calculateNetPay(grossPay, tax);
        assertThat(netPay).isEqualByComparingTo(new BigDecimal("11510.00"));
    }
}
