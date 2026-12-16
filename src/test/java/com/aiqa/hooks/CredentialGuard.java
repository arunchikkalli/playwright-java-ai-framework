package com.aiqa.hooks;

import org.junit.jupiter.api.Assumptions;

/**
 * Skips a scenario (via JUnit 5 TestAbortedException) when required
 * environment variables are not configured. Cucumber treats TestAbortedException
 * as a skip, so the scenario is reported as skipped rather than failed.
 */
public final class CredentialGuard {

    private static final String EMAIL_VAR    = "QA_SHOP_EMAIL";
    private static final String PASSWORD_VAR = "QA_SHOP_PASSWORD";

    private static final String[] DELIVERY_VARS = {
        "QA_SHOP_FULL_NAME", "QA_SHOP_STREET_ADDRESS",
        "QA_SHOP_CITY", "QA_SHOP_POSTCODE", "QA_SHOP_COUNTRY"
    };

    private CredentialGuard() {}

    /** Skips if QA_SHOP_EMAIL or QA_SHOP_PASSWORD is absent. */
    public static void requireShopCredentials() {
        String email    = System.getenv(EMAIL_VAR);
        String password = System.getenv(PASSWORD_VAR);
        Assumptions.assumeTrue(
            email != null && !email.isBlank() && password != null && !password.isBlank(),
            "Skipping: set " + EMAIL_VAR + " and " + PASSWORD_VAR
                + " environment variables to run shop credential scenarios."
        );
    }

    /** Skips if any delivery variable is absent (used by @checkout scenarios). */
    public static void requireDeliveryDetails() {
        for (String var : DELIVERY_VARS) {
            String value = System.getenv(var);
            Assumptions.assumeTrue(
                value != null && !value.isBlank(),
                "Skipping: set " + var
                    + " environment variable to run checkout delivery scenarios."
            );
        }
    }
}
