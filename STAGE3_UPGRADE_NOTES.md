# Stage 3 upgrade notes

Added `com.aiqa.generator.RequirementToTestGenerator` and `generate-tests.sh` to turn a business requirement into reviewable Cucumber and Playwright Java draft artifacts.

The generator reuses the existing local planning, test-case generation, and test-data agents. It currently recognizes common checkout/order, guest checkout, address, payment, login/authentication, and product-search language; unmatched requirements receive a generic scenario draft.

Generated files are isolated under `target/generated-tests` and do not change the active suite until reviewed and copied into `src/test`. Cucumber glue now includes the `com.aiqa.generated` root package for reviewed generated step definitions.

Validation performed in the build environment:
- Compiled the generator and local agent/orchestration Java sources with `javac --release 17 -Xlint:all`.
- Ran generation against checkout/address and login requirements.
- Parsed both generated JSON outputs successfully.
- Validated `generate-tests.sh` syntax and argument quoting.

A full `mvn clean test` was not run in this environment because Maven is not installed here. Run it on the user's Mac after extracting the ZIP.
