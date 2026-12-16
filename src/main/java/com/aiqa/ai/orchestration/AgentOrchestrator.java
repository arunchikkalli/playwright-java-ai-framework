package com.aiqa.ai.orchestration;

import com.aiqa.ai.agents.*;
import java.nio.file.Path;
import java.util.List;

/** Coordinates local Java rule-based agents. Outputs are advisory and never alter test outcomes. */
public class AgentOrchestrator {
    private final TestPlannerAgent planner = new TestPlannerAgent();
    private final TestCaseGeneratorAgent generator = new TestCaseGeneratorAgent();
    private final TestExecutionAgent execution = new TestExecutionAgent();
    private final LocatorIntelligenceAgent locator = new LocatorIntelligenceAgent();
    private final SelfHealingAgent healing = new SelfHealingAgent();
    private final FailureAnalysisAgent failure = new FailureAnalysisAgent();
    private final RootCauseAgent rootCause = new RootCauseAgent();
    private final TestDataAgent testData = new TestDataAgent();
    private final CodeReviewAgent codeReview = new CodeReviewAgent();
    private final RegressionAnalysisAgent regression = new RegressionAnalysisAgent();
    private final ReportingIntelligenceAgent reporting = new ReportingIntelligenceAgent();

    public static AgentOrchestrator configured() { return new AgentOrchestrator(); }

    public List<AgentResult> analyzeFailure(String evidence) {
        return List.of(failure.analyze(evidence), rootCause.diagnose(evidence), healing.diagnose(evidence));
    }

    /** Summary with no trend context. */
    public List<AgentResult> summarizeRun(String evidence) {
        return List.of(reporting.summarize(evidence));
    }

    /** Summary enriched with pass-rate delta read from archiveDir. */
    public List<AgentResult> summarizeRun(String evidence, Path archiveDir) {
        return List.of(reporting.summarizeWithTrend(evidence, archiveDir, 10));
    }

    public List<AgentResult> plan(String requirement) {
        return List.of(planner.plan(requirement), generator.generate(requirement), testData.propose(requirement));
    }

    public List<AgentResult> assessExecution(String context) { return List.of(execution.assess(context)); }
    public List<AgentResult> reviewChange(String change) { return List.of(regression.select(change)); }
    public List<AgentResult> inspectLocators(String evidence) { return List.of(locator.recommend(evidence)); }
    public List<AgentResult> reviewCode(String code) { return List.of(codeReview.review(code)); }
}
