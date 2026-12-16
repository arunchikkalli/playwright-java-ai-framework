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
  try {
   // Archive the current report so future runs can compute a pass-rate delta.
   java.nio.file.Path reportSrc = java.nio.file.Paths.get("target","aiqa-report.json");
   java.nio.file.Path archiveDir = java.nio.file.Paths.get("target","aiqa-report-archive");
   if(java.nio.file.Files.exists(reportSrc)){
    java.nio.file.Files.createDirectories(archiveDir);
    String stamp = java.time.Instant.now().toString().replace(':','-').replace('.','-');
    java.nio.file.Files.copy(reportSrc, archiveDir.resolve("report-"+stamp+".json"),
     java.nio.file.StandardCopyOption.REPLACE_EXISTING);
   }
   RunReport r=ReportService.get().snapshot();
   String evidence="Scenarios: "+r.scenarios.size()+", passed: "+r.passed+", failed: "+r.failed+", skipped: "+r.skipped+", durationMs: "+r.durationMs;
   ReportService.get().addAgents(AgentOrchestrator.configured().summarizeRun(evidence, archiveDir));
   ReportService.get().flush();
  } catch(Exception e){System.err.println("Final reporting summary failed: "+e.getMessage());}
 }
 @Before(order = 0)
 public void checkCredentials(Scenario scenario){
  java.util.Collection<String> tags = scenario.getSourceTagNames();
  if(tags.contains("@login") || tags.contains("@shop") || tags.contains("@checkout")){
   CredentialGuard.requireShopCredentials();
  }
  if(tags.contains("@checkout")){
   CredentialGuard.requireDeliveryDetails();
  }
 }
 @Before(order = 1)
 public void beforeScenario(Scenario scenario){
  started=System.currentTimeMillis();
  java.util.Collection<String> tags = scenario.getSourceTagNames();
  boolean needsCredentials = tags.contains("@login") || tags.contains("@shop") || tags.contains("@checkout");
  boolean needsDelivery    = tags.contains("@checkout");
  if(needsCredentials && !credentialsPresent()) return;
  if(needsDelivery    && !deliveryPresent())    return;
  if(!tags.contains("@agents")){
   context.initializeBrowser();
   String executionContext="Scenario: "+scenario.getName()+"\nTags: "+tags+"\nBrowser: "+com.aiqa.config.ConfigManager.getBrowser()+"\nHeadless: "+com.aiqa.config.ConfigManager.isHeadless();
   ReportService.get().addAgents(AgentOrchestrator.configured().assessExecution(executionContext));
  }
 }
 private static boolean credentialsPresent(){
  String e=System.getenv("QA_SHOP_EMAIL"), p=System.getenv("QA_SHOP_PASSWORD");
  return e!=null && !e.isBlank() && p!=null && !p.isBlank();
 }
 private static boolean deliveryPresent(){
  for(String v:new String[]{"QA_SHOP_FULL_NAME","QA_SHOP_STREET_ADDRESS","QA_SHOP_CITY","QA_SHOP_POSTCODE","QA_SHOP_COUNTRY"}){
   String val=System.getenv(v); if(val==null||val.isBlank()) return false;
  }
  return true;
 }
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
    ReportService.get().addAgents(AgentOrchestrator.configured().inspectLocators(evidence));
    for(AgentResult a:results) scenario.attach((a.agent()+" | "+a.status()+"\n"+a.summary()+"\n"+a.details()).getBytes(),"text/plain",a.agent());
   }
  } catch(Exception e){record.error="Evidence/AI processing error: "+e.getMessage();}
  if(scenario.isFailed()) record.error=record.error==null?"Scenario failed; inspect Cucumber output and screenshot.":record.error;
  ReportService.get().addScenario(record);
  try { if(context.getPage()!=null && scenario.isFailed()) scenario.attach(context.getPage().url().getBytes(),"text/plain","Failure URL"); } catch(Exception ignored){}
  context.closeBrowser();
 }
}
