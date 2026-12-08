# ADR 0005: minikube as local Kubernetes

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

We want to demonstrate a Kubernetes deployment without cloud costs.

## Decision

Use **minikube** with the Docker driver. Addons: `ingress`, `metrics-server` (required for the HPA) and `dashboard`.

## Alternatives considered

- **kind**: lighter and more common in CI, but requires installing ingress and metrics-server manually. It can be used in CI only, since the manifests are the same.
- **k3d**: lightweight, but with less learning-oriented documentation.
- **Real EKS**: has a cost and goes against the goal of running everything locally.

## Consequences

- ✅ Ready-made addons and a visual dashboard help with learning.
- ⚠️ Uses more resources than kind/k3d.
- ⚠️ Local images must be loaded with `minikube image load`.
