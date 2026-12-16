package com.aiqa.runners;
import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;
import static io.cucumber.junit.platform.engine.Constants.*;
@Suite @IncludeEngines("cucumber") @SelectClasspathResource("features")
@ConfigurationParameter(key=GLUE_PROPERTY_NAME,value="com.aiqa.steps,com.aiqa.hooks,com.aiqa.generated")
@ConfigurationParameter(key=PLUGIN_PROPERTY_NAME,value="pretty,html:target/cucumber-report.html,json:target/cucumber.json,junit:target/cucumber-junit.xml")
@ConfigurationParameter(key=ANSI_COLORS_DISABLED_PROPERTY_NAME,value="true")
@ConfigurationParameter(key=PLUGIN_PUBLISH_QUIET_PROPERTY_NAME,value="true")
public class RunCucumberTest {}
