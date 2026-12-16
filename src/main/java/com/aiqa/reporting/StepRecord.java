package com.aiqa.reporting;

/** One Cucumber step or lifecycle hook captured from the Cucumber JSON report. */
public class StepRecord {
    public String type;
    public String keyword;
    public String name;
    public String status;
    public long durationMs;
    public String error;
    public String location;
    public int line;
}
