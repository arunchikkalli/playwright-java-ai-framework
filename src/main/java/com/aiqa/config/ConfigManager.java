package com.aiqa.config;

public final class ConfigManager {
    private ConfigManager() {}
    public static String getBaseUrl() { return System.getProperty("baseUrl", "https://playwright-playground.com/shop"); }
    public static String getHomepageUrl() { return System.getProperty("homepageUrl", "https://playwright-playground.com"); }
    public static boolean isHeadless() { return Boolean.parseBoolean(System.getProperty("headless", "false")); }
    public static int getSlowMo() { return Integer.parseInt(System.getProperty("slowMo", "500")); }
    public static String getBrowser() { return System.getProperty("browser", "chromium"); }
}
