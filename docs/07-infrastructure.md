# 07. Infrastructure

## Environments

| Environment | Purpose | How it starts |
|---|---|---|
| **dev** | Day-to-day development | `docker compose up` (Postgres + MiniStack); apps run from the IDE/`mvn`/`ng serve` |
| **local-k8s** | Simulate production | minikube + Terraform + Docker images |
| **CI** | Automated tests | GitHub Actions + Testcontainers |

## Tools and versions

Managed by `mise.toml` at the repository root.

| Tool | Version |
|---|---|
| Java (Temurin) | 21 |
| Maven | 3.9+ |
| Spring Boot | 4.2.0 (Maven parent, not managed by mise; [ADR 0020](adr/0020-spring-boot-4-and-archunit.md)) |
| Node | 24 |
| Angular CLI | 22 |
| Terraform | 1.17 |
| minikube | 1.38 |
| kubectl / Helm | 1.35 / 4.x |
| Stripe CLI | via the `stripe/stripe-cli` container (no local install) |
| MailDev | via the `maildev/maildev` container (SMTP on port 1025, web UI on 1080) |

## Stripe (test mode)

| Variable | Where | Notes |
|---|---|---|
| `STRIPE_SECRET_KEY` | core-api (Secret) | `sk_test_...`; the app refuses `sk_live_` |
| `STRIPE_WEBHOOK_SECRET` | core-api (Secret) | `whsec_...`, generated locally by the Stripe CLI |
| `STRIPE_PUBLISHABLE_KEY` | frontend (config) | `pk_test_...`; public by design |
| `PAYMENT_GATEWAY` | core-api | `stripe` or `fake` (default: `fake` when no key is set) |

Webhooks in the local environment: Stripe cannot reach `localhost`, so the **Stripe CLI** receives the events and forwards them. It runs as an optional `docker-compose` service (`stripe/stripe-cli` image), using `STRIPE_SECRET_KEY`:

```bash
stripe listen --api-key $STRIPE_SECRET_KEY --forward-to core-api:8081/webhooks/stripe
stripe trigger payment_intent.amount_capturable_updated   # fires a test event
```

Without the CLI, the system is still correct: confirmation happens through the frontend notice or the expiration routine (see [ADR 0008](adr/0008-payments-with-stripe.md)).

Useful test cards: `4242 4242 4242 4242` (approved), `4000 0000 0000 0002` (declined), `4000 0027 6000 3184` (requires 3D Secure).

Automated tests do **not** use the real account: use cases use the `FakePaymentGateway`; the Stripe adapter is tested against [`stripe-mock`](https://github.com/stripe/stripe-mock) (container) and the webhook with locally signed payloads.

## TMDB

| Variable | Where | Notes |
|---|---|---|
| `TMDB_API_KEY` | core-api (Secret) | TMDB read access token; without it, the fixed movie list is used (ADR 0016) |

## Email (MailDev)

Emails (tickets and registration verification) are sent via **SMTP** to **MailDev**, which delivers nothing for real: it shows the messages in a web interface ([ADR 0014](adr/0014-guest-checkout.md)).

| Item | Value |
|---|---|
| SMTP | `maildev:1025` (inside compose/cluster) |
| Web interface | `http://localhost:1080` |
| `core-api` configuration | `spring.mail.host` / `spring.mail.port` |

On minikube, MailDev runs as a `Deployment` + `Service`, and the UI is exposed by the Ingress at `/mail` (or via `kubectl port-forward`).

## Docker

- One image per component: `frontend`, `bff`, `core-api`.
- **Multi-stage build**: a build stage (Maven/Node) and a slim runtime stage (JRE / nginx).
- Images run as a **non-root user**.
- `docker-compose.yml` for the `dev` environment.

## Kubernetes (minikube)

```
minikube start --driver=docker
minikube addons enable ingress
minikube addons enable metrics-server
```

Resources per component:

| Resource | Use |
|---|---|
| `Deployment` | frontend, bff, core-api |
| `Service` | ClusterIP for all; only the Ingress exposes frontend and BFF |
| `Ingress` | `/` → frontend, `/api` → BFF, `/webhooks/stripe` → core-api |
| `ConfigMap` | Endpoints, queue/bucket names, profiles |
| `Secret` | Database password, JWT private key (only in `core-api`), Stripe keys, TMDB key |
| `HorizontalPodAutoscaler` | core-api and BFF (CPU) |
| Probes | `/actuator/health/liveness` and `/readiness` |
| `StatefulSet` or Helm chart | PostgreSQL |

Local images are loaded into the cluster with `minikube image load` (no registry).

> ❓ **Open:** MiniStack inside the cluster (more "self-contained") or outside, via `host.minikube.internal`? And plain manifests, Kustomize or our own Helm chart?

## MiniStack

Emulates the AWS services used:

| Service | Resources |
|---|---|
| SQS | `reservation-expiration`, `ticket-generation`, `notification`, and a DLQ for each |
| SNS | `reservation-confirmed` (fan-out to `ticket-generation` and `notification`) |
| S3 | `poltrona-tickets` |
| CloudWatch Logs | Log groups `/poltrona/bff` and `/poltrona/core-api` |
| CloudWatch Metrics / Alarms | See [08](08-observability.md) |

> ❓ Confirm which CloudWatch APIs MiniStack supports (Logs, PutMetricData, Alarms) before the observability phase.

## Terraform

```
infra/terraform/
├── modules/
│   ├── messaging/       # SQS, DLQs, SNS and subscriptions
│   ├── storage/         # S3 bucket
│   ├── observability/   # log groups, alarms
│   └── k8s-app/         # Deployment, Service, HPA... (kubernetes provider)
└── envs/
    └── local/           # aws provider pointing to MiniStack + kubernetes/helm providers pointing to minikube
```

The `aws` provider is configured with `endpoints` pointing to MiniStack, `skip_credentials_validation`, `skip_requesting_account_id` and dummy credentials.
