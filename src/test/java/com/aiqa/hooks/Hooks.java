package com.aiqa.hooks;

import com.aiqa.ai.agents.AgentResult;
import com.aiqa.ai.orchestration.AgentOrchestrator;
import com.aiqa.context.TestContext;
import com.aiqa.reporting.*;
import com.microsoft.playwright.Page;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.AfterAll;
import io.cucumber.java.Scenario;
import java.nio.file.*;
import java.util.*;

public class Hooks {
 private final TestContext context; private long started;
 public Hooks(TestContext context){this.context=context;}
 @AfterAll public static void afterAll(){
  try { RunReport r=ReportService.get().snapshot(); String evidence="Scenarios: "+r.scenarios.size()+", passed: "+r.passed+", failed: "+r.failed+", skipped: "+r.skipped+", durationMs: "+r.durationMs;
   ReportService.get().addAgents(AgentOrchestrator.configured().summarizeRun(evidence)); ReportService.get().flush();
  } catch(Exception e){System.err.println("Final reporting summary failed: "+e.getMessage());}
 }
 @Before public void beforeScenario(Scenario scenario){started=System.currentTimeMillis();if(!scenario.getSourceTagNames().contains("@agents"))context.initializeBrowser();}
 @After public void afterScenario(Scenario scenario){
  ScenarioRecord record=new ScenarioRecord();record.name=scenario.getName();record.feature=scenario.getUri().toString();
  record.status=scenario.getStatus().name();record.durationMs=System.currentTimeMillis()-started;
  scenario.getSourceTagNames().forEach(record.tags::add);
  try {
   if(scenario.isFailed() && context.getPage()!=null){
    Path dir=Paths.get("target","screenshots");Files.createDirectories(dir);
    String safe=scenario.getName().replaceAll("[^a-zA-Z0-9._-]","_");
    Path shot=dir.resolve(safe+"-"+System.currentTimeMillis()+".png");
    context.getPage().screenshot(new Page.ScreenshotOptions().setPath(shot).setFullPage(true));
    record.screenshot="target/screenshots/"+shot.getFileName();
    String evidence="Scenario: "+scenario.getName()+"\nStatus: FAILED\nError: "+scenario.getStatus()+"\nURL: "+context.getPage().url()+"\nTitle: "+context.getPage().title();
    List<AgentResult> results=AgentOrchestrator.configured().analyzeFailure(evidence);
    ReportService.get().addAgents(results);
    for(AgentResult a:results) scenario.attach((a.agent()+" | "+a.status()+"\n"+a.summary()+"\n"+a.details()).getBytes(),"text/plain",a.agent());
   }
  } catch(Exception e){record.error="Evidence/AI processing error: "+e.getMessage();}
  if(scenario.isFailed()) record.error=record.error==null?"Scenario failed; inspect Cucumber output and screenshot.":record.error;
  ReportService.get().addScenario(record);
  try { if(context.getPage()!=null && scenario.isFailed()) scenario.attach(context.getPage().url().getBytes(),"text/plain","Failure URL"); } catch(Exception ignored){}
  context.closeBrowser();ReportService.get().flush();
 }
}
