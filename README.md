# wifi-hotspot-system
Captive-portal Wi-Fi hotspot with mobile-money payments, time-based access and an admin dashboard. React + Spring Boot + PostgreSQL + Docker.
[![CI](https://github.com/chifie/wifi-hotspot-system/actions/workflows/ci.yml/badge.svg)](https://github.com/chifie/wifi-hotspot-system/actions/workflows/ci.yml)

## Payments

Payments are controlled by the `PAYMENT_PROVIDER` setting.

| Mode | `PAYMENT_PROVIDER` | What happens |
|---|---|---|
| Development / tests | `mock` (default) | No real money moves and no phone prompt (STK push) is sent. Purchases are simulated so the full flow can be tested. |
| Production | a real gateway provider | Customers get a payment prompt on their phone and confirm with their PIN. |

- Integration with a real mobile-money gateway (e.g. M-Pesa, Airtel Money, Mixx by Yas) is planned.
- For safety, the app refuses to start in production with `mock` payments or development keys.
- Real gateway keys and `PAYMENT_WEBHOOK_SECRET` are set as environment variables, never committed to the repo.
