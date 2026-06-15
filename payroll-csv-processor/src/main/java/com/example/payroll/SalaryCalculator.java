package com.example.payroll;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

public class SalaryCalculator {

    private static final Logger log = LoggerFactory.getLogger(SalaryCalculator.class);
    private static final BigDecimal DEDUCTION = new BigDecimal("5000");

    private static final class TaxBracket {
        final BigDecimal upperBound;
        final BigDecimal rate;
        final BigDecimal quickDeduction;
        TaxBracket(BigDecimal upperBound, BigDecimal rate, BigDecimal quickDeduction) {
            this.upperBound = upperBound;
            this.rate = rate;
            this.quickDeduction = quickDeduction;
        }
    }

    private static final List<TaxBracket> BRACKETS = List.of(
            new TaxBracket(new BigDecimal("3000"),  new BigDecimal("0.03"), BigDecimal.ZERO),
            new TaxBracket(new BigDecimal("12000"), new BigDecimal("0.10"), new BigDecimal("210")),
            new TaxBracket(new BigDecimal("25000"), new BigDecimal("0.20"), new BigDecimal("1410")),
            new TaxBracket(new BigDecimal("35000"), new BigDecimal("0.25"), new BigDecimal("2660")),
            new TaxBracket(new BigDecimal("55000"), new BigDecimal("0.30"), new BigDecimal("4410")),
            new TaxBracket(new BigDecimal("80000"), new BigDecimal("0.35"), new BigDecimal("7160")),
            new TaxBracket(new BigDecimal("999999999"), new BigDecimal("0.45"), new BigDecimal("15160"))
    );

    private BigDecimal scale2(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateBonus(BigDecimal baseSalary, String department, String grade,
                                     Map<String, BigDecimal> bonusRules) {
        String key = department + "|" + grade;
        BigDecimal ratio = bonusRules.get(key);
        if (ratio == null) {
            log.warn("No bonus rule for key: {}", key);
            return BigDecimal.ZERO.setScale(2);
        }
        return scale2(baseSalary.multiply(ratio));
    }

    public BigDecimal calculateGrossPay(BigDecimal baseSalary, BigDecimal bonus) {
        return scale2(baseSalary.add(bonus));
    }

    public BigDecimal calculateIncomeTax(BigDecimal grossPay) {
        BigDecimal taxableIncome = grossPay.subtract(DEDUCTION);
        if (taxableIncome.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        for (TaxBracket bracket : BRACKETS) {
            if (taxableIncome.compareTo(bracket.upperBound) <= 0) {
                return scale2(taxableIncome.multiply(bracket.rate).subtract(bracket.quickDeduction));
            }
        }
        TaxBracket last = BRACKETS.get(BRACKETS.size() - 1);
        return scale2(taxableIncome.multiply(last.rate).subtract(last.quickDeduction));
    }

    public BigDecimal calculateNetPay(BigDecimal grossPay, BigDecimal incomeTax) {
        return scale2(grossPay.subtract(incomeTax));
    }
}
