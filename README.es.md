# Poltrona

[English](README.md) · [Português](README.pt-BR.md) · **Español**

> Elige tu butaca en el cine.

**Poltrona** ("butaca" en portugués, el nombre que se le da a un asiento de cine en Brasil) es un sistema de **venta de entradas de cine** con **reserva temporal de asientos**: el usuario elige una película en cartelera y una función, selecciona asientos en el **mapa de la sala**, los asientos quedan reservados durante 10 minutos y la compra se confirma con un pago mediante **Stripe** (modo de prueba), generando una entrada en PDF.

Un proyecto personal de estudio y portafolio, centrado en:

- **Java 21 + Spring Boot** con **arquitectura hexagonal**
- Frontend en **Angular** y un **BFF** (Backend for Frontend)
- **Docker**, **Kubernetes** (minikube) y **Terraform**
- Servicios de AWS emulados localmente con **MiniStack** (SQS, SNS, S3, **CloudWatch**)
- Películas en cartelera obtenidas de la API de **TMDB**
- Pagos con **Stripe** (Payment Intents, captura manual, webhooks)
- **Compra como invitado** (sin registro), con entradas enviadas por correo electrónico (MailDev)

> No se utilizan recursos reales de AWS: todo se ejecuta localmente. Stripe se usa solo en modo de prueba y es opcional: sin claves, el sistema utiliza una pasarela de pago simulada. Del mismo modo, sin una clave de TMDB, se usa una lista fija de películas.

> Este producto utiliza la API de TMDB, pero no está avalado ni certificado por TMDB.

## Documentación

Toda la documentación se encuentra en [`docs/`](docs/README.md): requisitos, dominio, arquitectura, decisiones (ADRs) y hoja de ruta. El código y la documentación están en inglés ([ADR 0018](docs/adr/0018-documentation-in-english.md)); la interfaz del producto está en portugués de Brasil.

## Estado

✅ Fase 0 completada: documentación y definición del proyecto.

✅ Fase 1 completada: dominio y casos de uso.

🚧 En curso: Fase 2, persistencia y API ([hoja de ruta](docs/09-roadmap.md)).
