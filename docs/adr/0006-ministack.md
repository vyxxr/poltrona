# ADR 0006: MiniStack to emulate AWS services

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The project wants to demonstrate the use of SQS, SNS, S3 and CloudWatch without an AWS account and at no cost.

## Decision

Use **MiniStack** as the local AWS emulator. The applications use the **AWS SDK v2** normally, only with the endpoint overridden by configuration. Terraform uses the `aws` provider with `endpoints` pointing to MiniStack.

## Alternatives considered

- **Real AWS (free tier)**: risk of costs and requires credential management.
- **LocalStack**: popular, but relevant features now require a paid plan.
- **Non-AWS alternatives (RabbitMQ, MinIO, Prometheus)**: they work, but do not demonstrate the desired AWS skills.

## Consequences

- ✅ The same code and the same Terraform would work against real AWS, changing only the configuration.
- ⚠️ The emulator's API coverage may be partial (especially CloudWatch Alarms/Dashboards); check before phase 7.
