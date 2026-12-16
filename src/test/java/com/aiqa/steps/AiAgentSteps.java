package com.aiqa.steps;
import com.aiqa.ai.orchestration.AgentOrchestrator;
import com.aiqa.reporting.ReportService;
import io.cucumber.java.en.When;
public class AiAgentSteps {
 @When("AI agents plan tests for {string}") public void plan(String requirement){ReportService.get().addAgents(AgentOrchestrator.configured().plan(requirement));ReportService.get().flush();}
 @When("AI agents review the change {string}") public void review(String change){ReportService.get().addAgents(AgentOrchestrator.configured().reviewChange(change));ReportService.get().flush();}
 @When("AI agents review the code {string}") public void reviewCode(String code){ReportService.get().addAgents(AgentOrchestrator.configured().reviewCode(code));ReportService.get().flush();}
 @When("AI agents inspect locators for {string}") public void inspectLocators(String evidence){ReportService.get().addAgents(AgentOrchestrator.configured().inspectLocators(evidence));ReportService.get().flush();}
}
