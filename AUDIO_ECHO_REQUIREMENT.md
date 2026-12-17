# Audio – Echo Bluetooth Speaker requirement

## Implemented Cucumber flow

Feature: `src/test/resources/features/audio-echo-bluetooth-speaker-checkout.feature`

The scenario signs in with the configured QA account, selects Audio, adds Echo Bluetooth Speaker from its own product card, proceeds through checkout, enters synthetic delivery data, selects Pick up in store, and asserts that the Payment page is displayed. It deliberately does not submit an order.

## Required environment variables

- `QA_SHOP_EMAIL`
- `QA_SHOP_PASSWORD`
- `QA_SHOP_FULL_NAME`
- `QA_SHOP_STREET_ADDRESS`
- `QA_SHOP_CITY`
- `QA_SHOP_POSTCODE`
- `QA_SHOP_COUNTRY`

Use a valid demo QA account and synthetic customer details only. Do not use real payment details.

## Run only this requirement

```bash
mvn -Dtest=RunCucumberTest -Dcucumber.filter.tags='@audio' test
```

## Run the full Cucumber suite

```bash
mvn clean test
```

The scenario is not tagged `@draft`, so the project's `not @draft` Cucumber filter does not exclude it. A successful compilation is not proof of runtime success; the scenario must pass on the user's machine with valid credentials and environment data.
