package com.aiqa.reporting;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ScenarioRecord {
    public String name;
    public String feature;
    public String featureName;
    public String cucumberId;
    public String status;
    public String error;
    public String screenshot;
    public int line;
    public long durationMs;
    public long stepDurationMs;
    public Instant startedAt = Instant.now();
    public List<String> tags = new ArrayList<>();
    public List<StepRecord> steps = new ArrayList<>();
}
