package com.aiqa.reporting;

import com.aiqa.ai.agents.AgentResult;
import com.aiqa.ai.orchestration.AgentOrchestrator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.nio.file.*;
import java.util.*;

/** Writes machine-readable run history and a self-contained HTML dashboard. */
public class ReportService {
 private static final ReportService INSTANCE=new ReportService();
 private final ObjectMapper mapper=new ObjectMapper().findAndRegisterModules().enable(SerializationFeature.INDENT_OUTPUT);
 private final RunReport report=new RunReport(); private final long runStarted=System.currentTimeMillis();
 private volatile boolean dirty=false;
 private ReportService(){}
 public static ReportService get(){return INSTANCE;}
 public synchronized void addScenario(ScenarioRecord record){report.add(record);dirty=true;}
 public synchronized void addAgents(List<AgentResult> results){report.agentResults.addAll(results);dirty=true;}
 public synchronized RunReport snapshot(){report.recount();return report;}
 public synchronized void flush(){
  if(!dirty)return;
  try { Path dir=Paths.get("target","aiqa-report");Files.createDirectories(dir);report.recount();
   mapper.writeValue(dir.resolve("report.json").toFile(),report);
   mapper.writeValue(Paths.get("target","aiqa-report.json").toFile(),report);
   Files.writeString(dir.resolve("index.html"),dashboard(report),StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE);
   dirty=false;
  } catch(Exception e){System.err.println("Report generation failed: "+e.getMessage());}
 }
 private String dashboard(RunReport r){
  String json;
  try { json=mapper.writeValueAsString(r); } catch(Exception e) { json="{}"; }
  // Prevent report values from terminating the inline script element.
  String safe=json.replace("<", "\\u003c").replace(">", "\\u003e").replace("&", "\\u0026");
  return """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="color-scheme" content="dark"><title>AIQA · Execution Dashboard</title>
<style>
:root{color-scheme:dark;--bg:#08111f;--panel:#111e30;--panel2:#16263b;--line:#263951;--text:#e8eef7;--muted:#9aabc0;--green:#39d6a0;--red:#ff7185;--amber:#f5c66b;--blue:#83b8ff;--shadow:0 14px 34px #0003}
*{box-sizing:border-box}body{margin:0;background:radial-gradient(ellipse at 15% -10%,#193354 0,transparent 38%),var(--bg);color:var(--text);font:14px/1.55 Inter,ui-sans-serif,system-ui,-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif}
header{padding:30px max(24px,calc((100vw - 1240px)/2));border-bottom:1px solid var(--line);background:#0c1829dd}main{max-width:1240px;margin:auto;padding:28px 24px 56px}.top{display:flex;align-items:flex-start;justify-content:space-between;gap:18px}.eyebrow{color:var(--blue);font-size:11px;font-weight:800;letter-spacing:.16em;text-transform:uppercase}h1{font-size:clamp(24px,4vw,34px);letter-spacing:-.04em;margin:5px 0}h2{font-size:17px;margin:0 0 5px;letter-spacing:-.02em}.sub,.muted{color:var(--muted)}.sub{margin:3px 0 0}.run-pill,.status{display:inline-flex;align-items:center;gap:7px;border:1px solid var(--line);border-radius:999px;padding:6px 11px;font-size:12px;font-weight:700;white-space:nowrap}.dot{width:7px;height:7px;border-radius:50%;background:var(--green);display:inline-block}.run-pill{color:var(--green);background:#12312666}
.metrics{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:14px;margin:24px 0}.card{background:linear-gradient(145deg,#15263b,#101c2d);border:1px solid var(--line);border-radius:15px;box-shadow:var(--shadow)}.metric{padding:17px 18px;min-height:112px}.metric-label{color:var(--muted);font-size:12px;font-weight:650}.metric-value{font-size:30px;font-weight:800;letter-spacing:-.04em;margin-top:7px}.green{color:var(--green)}.red{color:var(--red)}.amber{color:var(--amber)}.blue{color:var(--blue)}
.panel{padding:20px;margin:18px 0}.section-head{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:15px}.section-note{color:var(--muted);font-size:12px}.completion{display:flex;align-items:center;gap:12px;margin:14px 0 4px}.track{height:9px;background:#26364b;border-radius:99px;overflow:hidden;flex:1}.track>span{display:block;height:100%;width:0;background:linear-gradient(90deg,#26bd8a,#75e1bd);border-radius:99px}.completion strong{font-size:13px;min-width:42px;text-align:right}
.toolbar{display:flex;gap:10px;flex-wrap:wrap;margin:12px 0}.search{flex:1;min-width:190px;background:#0b1727;border:1px solid var(--line);border-radius:9px;color:var(--text);padding:10px 12px;font:inherit}.filter{background:#0b1727;border:1px solid var(--line);color:var(--text);border-radius:9px;padding:9px 12px;font:inherit}.table-wrap{overflow-x:auto}table{width:100%;border-collapse:collapse;min-width:720px}th{text-align:left;color:var(--muted);font-size:11px;letter-spacing:.08em;text-transform:uppercase;font-weight:750;padding:11px 12px;border-bottom:1px solid var(--line)}td{padding:13px 12px;border-bottom:1px solid #26395199;vertical-align:top}tbody tr:hover{background:#ffffff06}.feature{color:var(--muted);font-size:11px;overflow-wrap:anywhere}.scenario-name{font-weight:650}.status{padding:4px 9px;font-size:10px;letter-spacing:.04em}.status.passed,.status.completed{color:var(--green);border-color:#28664f;background:#123b2b66}.status.failed{color:var(--red);border-color:#733b4b;background:#4a1e2a66}.status.skipped{color:var(--amber);border-color:#725a30;background:#49371966}.status.other{color:var(--muted)}.evidence{font-size:12px;color:var(--muted);overflow-wrap:anywhere}.empty{padding:24px;text-align:center;color:var(--muted)}.steps details{min-width:250px}.steps summary{cursor:pointer;color:var(--blue);font-size:12px}.step-list{margin:9px 0 0;padding:0;list-style:none;min-width:360px}.step-list li{display:grid;grid-template-columns:54px minmax(160px,1fr) auto;gap:8px;padding:8px 0;border-top:1px solid #26395199;font-size:11px}.step-kind{color:var(--muted);text-transform:uppercase;font-size:9px;font-weight:800}.step-name{overflow-wrap:anywhere}.step-time{color:var(--muted);white-space:nowrap}.step-error{grid-column:2/4;color:var(--red);white-space:pre-wrap;overflow-wrap:anywhere}.screenshot-link{color:var(--blue);text-decoration:none}.screenshot-link:hover{text-decoration:underline}
.agent-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}.agent{border:1px solid var(--line);background:#0d1a2b;border-radius:12px;overflow:hidden}.agent summary{cursor:pointer;list-style:none;padding:15px;display:flex;align-items:center;justify-content:space-between;gap:10px}.agent summary::-webkit-details-marker{display:none}.agent-title{font-weight:750}.agent-summary{font-size:12px;color:var(--muted);margin-top:3px}.agent-body{padding:0 15px 15px}.agent-body pre,.metadata{white-space:pre-wrap;overflow-wrap:anywhere;background:#081321;border:1px solid #22354b;border-radius:9px;padding:13px;color:#c7d5e7;font:12px/1.6 ui-monospace,SFMono-Regular,Menlo,monospace;margin:8px 0 0}.agent-counts{display:flex;gap:8px;flex-wrap:wrap}.mini{border:1px solid var(--line);border-radius:9px;padding:8px 11px;color:var(--muted);font-size:12px}.meta-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}.meta-item{padding:12px;background:#0d1a2b;border:1px solid var(--line);border-radius:10px;min-width:0}.meta-item small{display:block;color:var(--muted);margin-bottom:4px}.meta-item strong{overflow-wrap:anywhere;font-size:12px}.footer{text-align:center;color:#71839a;font-size:11px;padding:18px}
@media(max-width:850px){.metrics{grid-template-columns:repeat(2,minmax(0,1fr))}.metrics .metric:last-child{grid-column:span 2}.agent-grid{grid-template-columns:1fr}.meta-grid{grid-template-columns:1fr 1fr}.top{display:block}.run-pill{margin-top:14px;display:inline-flex}}
@media(max-width:480px){main{padding:20px 14px 40px}header{padding:22px 14px}.metrics{gap:9px}.metric{padding:13px;min-height:96px}.metric-value{font-size:25px}.panel{padding:14px}.meta-grid{grid-template-columns:1fr}}
</style></head>
<body>
<header><div class="top"><div><div class="eyebrow">Quality engineering · Run insights</div><h1>Playwright Java <span style="color:var(--blue)">/</span> Local QA Agents</h1><p class="sub">Execution dashboard · <span id="generatedAt">Loading run…</span></p></div><div class="run-pill"><span class="dot"></span> LOCAL JAVA RULES</div></div></header>
<main>
<section class="metrics" aria-label="Execution metrics">
 <div class="card metric"><div class="metric-label">Total scenarios</div><div class="metric-value" id="total">0</div></div>
 <div class="card metric"><div class="metric-label">Passed</div><div class="metric-value green" id="passed">0</div></div>
 <div class="card metric"><div class="metric-label">Failed</div><div class="metric-value red" id="failed">0</div></div>
 <div class="card metric"><div class="metric-label">Skipped</div><div class="metric-value amber" id="skipped">0</div></div>
 <div class="card metric"><div class="metric-label">Execution duration</div><div class="metric-value blue" id="duration">0s</div></div>
</section>
<section class="card panel"><div class="section-head"><div><h2>Scenario health</h2><div class="section-note">Scenario outcome distribution for this run</div></div><div class="status other" id="healthStatus">Awaiting data</div></div><div class="completion"><div class="track" id="passTrack"><span id="passBar"></span></div><strong id="passRate">0%</strong></div><div class="section-note" id="passCaption">No scenarios recorded.</div></section>
<section class="card panel"><div class="section-head"><div><h2>Step execution</h2><div class="section-note">Individual Cucumber steps, lifecycle hooks, status, timing, and failure messages</div></div><span class="mini" id="hookCount">0 hooks</span></div><div class="agent-counts"><span class="mini"><b class="green" id="passedSteps">0</b> passed steps</span><span class="mini"><b class="red" id="failedSteps">0</b> failed steps</span><span class="mini"><b class="amber" id="skippedSteps">0</b> skipped steps</span><span class="mini"><b id="totalSteps">0</b> total steps</span></div></section>
<section class="card panel"><div class="section-head"><div><h2>Scenario results</h2><div class="section-note">Search and filter the executed Cucumber scenarios</div></div><span class="mini" id="scenarioCount">0 records</span></div><div class="toolbar"><input class="search" id="scenarioSearch" type="search" placeholder="Search scenario or feature…" aria-label="Search scenarios"><select class="filter" id="statusFilter" aria-label="Filter by status"><option value="ALL">All statuses</option><option value="PASSED">Passed</option><option value="FAILED">Failed</option><option value="SKIPPED">Skipped</option></select></div><div class="table-wrap"><table><thead><tr><th>Scenario / feature</th><th>Status</th><th>Duration</th><th>Steps</th><th>Evidence</th></tr></thead><tbody id="scenarios"></tbody></table></div></section>
<section class="card panel"><div class="section-head"><div><h2>Local Java agent activity</h2><div class="section-note">Deterministic, rule-based recommendations. Agent status is separate from scenario status.</div></div><span class="mini" id="agentCount">0 agents</span></div><div class="agent-counts" id="agentCounts"></div><div class="agent-grid" id="agents" style="margin-top:14px"></div></section>
<section class="card panel"><div class="section-head"><div><h2>Run metadata</h2><div class="section-note">Identifiers and report generation details</div></div></div><div class="meta-grid" id="meta"></div></section>
<div class="footer">AIQA · Self-contained report · No external AI service required</div>
</main>
<!-- __AIQA_REPORT__ -->
<script>
const r=__DATA__;
const $=id=>document.getElementById(id);
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function dateValue(v){if(v==null)return '—';if(typeof v==='number')return new Date(v<1e12?v*1000:v).toLocaleString();if(Array.isArray(v))return new Date((Number(v[0]||0)*1000)+(Number(v[1]||0)/1e6)).toLocaleString();const d=new Date(v);return Number.isNaN(d.getTime())?String(v):d.toLocaleString();}
function statusClass(s){const x=String(s||'').toLowerCase();return ['passed','failed','skipped','completed'].includes(x)?x:'other';}
const scenarios=Array.isArray(r.scenarios)?r.scenarios:[],agents=Array.isArray(r.agentResults)?r.agentResults:[];
const passed=Number(r.passed??scenarios.filter(s=>s.status==='PASSED').length),failed=Number(r.failed??scenarios.filter(s=>s.status==='FAILED').length),skipped=Number(r.skipped??scenarios.filter(s=>s.status==='SKIPPED').length),total=scenarios.length;
const rate=total?Math.round((passed/total)*100):0;
$('generatedAt').textContent=dateValue(r.generatedAt);$('total').textContent=total;$('passed').textContent=passed;$('failed').textContent=failed;$('skipped').textContent=skipped;$('duration').textContent=((Number(r.durationMs)||0)/1000).toFixed(2)+'s';
if(total===0){$('passBar').style.width='0%';$('passTrack').style.display='flex';$('passTrack').style.alignItems='center';$('passTrack').style.justifyContent='center';$('passTrack').style.color='var(--muted)';$('passTrack').style.fontSize='11px';$('passTrack').textContent='No data';}else{$('passBar').style.width=rate+'%';}
$('passRate').textContent=rate+'%';$('passCaption').textContent=total?`${passed} of ${total} scenarios passed · ${failed} failed · ${skipped} skipped`:'No scenarios recorded.';
$('healthStatus').textContent=total&&failed===0&&skipped===0?'All scenarios passed':failed>0?'Failures detected':total?'Run has skipped scenarios':'No execution data';$('healthStatus').className='status '+(failed?'failed':total&&skipped===0?'passed':'other');
$('passedSteps').textContent=Number(r.passedSteps)||0;$('failedSteps').textContent=Number(r.failedSteps)||0;$('skippedSteps').textContent=Number(r.skippedSteps)||0;$('totalSteps').textContent=Number(r.stepCount)||0;$('hookCount').textContent=(Number(r.hookCount)||0)+' hooks';
function renderScenarios(){const q=$('scenarioSearch').value.trim().toLowerCase(),f=$('statusFilter').value;const rows=scenarios.filter(s=>(f==='ALL'||s.status===f)&&(`${s.name||''} ${s.feature||''} ${(s.tags||[]).join(' ')}`).toLowerCase().includes(q));$('scenarioCount').textContent=`${rows.length} / ${total} records`;if(!rows.length){$('scenarios').innerHTML='<tr><td colspan="5" class="empty">No scenarios match this filter.</td></tr>';return;}$('scenarios').innerHTML=rows.map(s=>{const steps=Array.isArray(s.steps)?s.steps:[],actual=steps.filter(x=>x.type!=='HOOK'),hooks=steps.filter(x=>x.type==='HOOK');const stepMarkup=steps.length?`<details><summary>View ${actual.length} steps · ${hooks.length} hooks</summary><ul class="step-list">${steps.map(x=>`<li><span class="step-kind">${esc(x.type==='HOOK'?(x.keyword||'HOOK'):(x.keyword||'STEP'))}</span><span class="step-name">${esc(x.name||'Unnamed step')} <span class="status ${statusClass(x.status)}">${esc(x.status||'UNKNOWN')}</span></span><span class="step-time">${Number(x.durationMs)||0} ms</span>${x.error?`<span class="step-error">${esc(x.error)}</span>`:''}${x.location?`<span class="step-error">${esc(x.location)}</span>`:''}</li>`).join('')}</ul></details>`:'<span class="muted">Step details unavailable</span>';const shot=s.screenshot?String(s.screenshot).replace(/^target\\//,'../'):null;return `<tr><td><div class="scenario-name">${esc(s.name)}</div><div class="feature">${esc(s.featureName||s.feature)}${s.line?' · line '+esc(s.line):''}${s.tags?.length?' · '+esc(s.tags.join(' ')):''}</div></td><td><span class="status ${statusClass(s.status)}">${esc(s.status||'UNKNOWN')}</span></td><td>${Number(s.durationMs)||0} ms</td><td class="steps">${stepMarkup}</td><td class="evidence">${shot?`<a class="screenshot-link" href="${esc(shot)}" target="_blank" rel="noopener">Open screenshot</a>`:'No screenshot'}${s.error?`<details><summary>View error</summary><pre>${esc(s.error)}</pre></details>`:''}</td></tr>`;}).join('');}
$('scenarioSearch').addEventListener('input',renderScenarios);$('statusFilter').addEventListener('change',renderScenarios);renderScenarios();
const agentCompleted=agents.filter(a=>a.status==='COMPLETED').length,agentFailed=agents.filter(a=>a.status==='FAILED').length,agentSkipped=agents.filter(a=>a.status==='SKIPPED').length;$('agentCount').textContent=`${agents.length} agents`;$('agentCounts').innerHTML=`<span class="mini"><b class="green">${agentCompleted}</b> completed</span><span class="mini"><b class="red">${agentFailed}</b> failed</span><span class="mini"><b class="amber">${agentSkipped}</b> skipped</span>`;
$('agents').innerHTML=agents.length?agents.map((a,i)=>`<details class="agent" ${i===0?'open':''}><summary><div><div class="agent-title">${esc(a.agent||'Unnamed agent')}</div><div class="agent-summary">${esc(a.summary||'No summary supplied')}</div></div><span class="status ${statusClass(a.status)}">${esc(a.status||'UNKNOWN')}</span></summary><div class="agent-body"><div class="section-note">Completed / recorded: ${esc(dateValue(a.timestamp))}</div><pre>${esc(a.details||'No details supplied.')}</pre></div></details>`).join(''):'<div class="empty">No agent results were recorded for this run.</div>';
const metadata=[['Run ID',r.runId||'—'],['Generated at',dateValue(r.generatedAt)],['Execution duration',((Number(r.durationMs)||0)/1000).toFixed(2)+' seconds'],['Scenario records',String(total)],['Agent records',String(agents.length)],['Cucumber steps',String(Number(r.stepCount)||0)],['Lifecycle hooks',String(Number(r.hookCount)||0)],['Analysis mode','LOCAL_JAVA_RULES · No external AI/API']];$('meta').innerHTML=metadata.map(([k,v])=>`<div class="meta-item"><small>${esc(k)}</small><strong>${esc(v)}</strong></div>`).join('');
</script></body></html>
""".replace("<!-- __AIQA_REPORT__ -->", "<!-- __AIQA_REPORT__ -->\n<script>\nconst r="+safe+";");
 }
 /**
  * Writes an empty-state dashboard to target/aiqa-report/ during the compile phase
  * so DashboardServer and open-dashboard.sh have something to serve before a test run.
  * Never overwrites an existing index.html that was produced by a real test run.
  */
 public static void main(String[] args) {
  Path dir = Paths.get("target", "aiqa-report");
  Path html = dir.resolve("index.html");
  Path json = dir.resolve("report.json");
  try {
   if (Files.exists(html)) { System.out.println("AIQA dashboard already present; placeholder skipped."); return; }
   Files.createDirectories(dir);
   ReportService svc = new ReportService();
   svc.report.recount();
   ObjectMapper m = svc.mapper;
   m.writeValue(json.toFile(), svc.report);
   Files.writeString(html, svc.dashboard(svc.report),
    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
   System.out.println("AIQA placeholder dashboard written to " + html.toAbsolutePath());
  } catch (Exception e) { System.err.println("Placeholder dashboard generation failed: " + e.getMessage()); }
 }
}
