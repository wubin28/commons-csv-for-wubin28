package com.example.payroll.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ProcessingSummary {

    private int processedCount;
    private int generatedCount;
    private int skippedCount;
    private int skippedBonusCount;
    private int unmatchedAttendanceCount;
    private final List<String> warnings = new ArrayList<>();

    public int getProcessedCount() { return processedCount; }
    public int getGeneratedCount() { return generatedCount; }
    public int getSkippedCount() { return skippedCount; }
    public int getSkippedBonusCount() { return skippedBonusCount; }
    public int getUnmatchedAttendanceCount() { return unmatchedAttendanceCount; }
    public List<String> getWarnings() { return Collections.unmodifiableList(warnings); }

    public void incrementProcessedCount() { processedCount++; }
    public void setGeneratedCount(final int count) { generatedCount = count; }
    public void incrementSkippedCount() { skippedCount++; }
    public void incrementSkippedBonusCount() { skippedBonusCount++; }
    public void incrementUnmatchedAttendanceCount() { unmatchedAttendanceCount++; }
    public void addWarning(final String warning) { warnings.add(warning); }
}
