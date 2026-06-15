package com.example.payroll;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ProcessingSummary {
    private int processedCount;
    private int skippedCount;
    private final List<String> warnings = new ArrayList<>();
    private Path outputPath;

    public int getProcessedCount() { return processedCount; }
    public void incrementProcessed() { processedCount++; }

    public int getSkippedCount() { return skippedCount; }
    public void incrementSkipped() { skippedCount++; }

    public List<String> getWarnings() { return warnings; }
    public void addWarning(String warning) { warnings.add(warning); }

    public Path getOutputPath() { return outputPath; }
    public void setOutputPath(Path outputPath) { this.outputPath = outputPath; }
}
