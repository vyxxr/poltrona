# Poltrona

[English](README.md) · **Português** · [Español](README.es.md)

> Escolha sua poltrona no cinema.

**Poltrona** é um sistema de **venda de ingressos de cinema** com **reserva temporária de assentos**: o usuário escolhe um filme em cartaz e uma sessão, seleciona assentos no **mapa da sala**, os assentos ficam reservados por 10 minutos e a compra é confirmada com um pagamento via **Stripe** (modo de teste), gerando um ingresso em PDF.

Um projeto pessoal de estudo e portfólio, com foco em:

- **Java 21 + Spring Boot** com **arquitetura hexagonal**
- Frontend em **Angular** e um **BFF** (Backend for Frontend)
- **Docker**, **Kubernetes** (minikube) e **Terraform**
- Serviços da AWS emulados localmente com **MiniStack** (SQS, SNS, S3, **CloudWatch**)
- Filmes em cartaz vindos da API do **TMDB**
- Pagamentos com **Stripe** (Payment Intents, captura manual, webhooks)
- **Checkout como convidado** (sem cadastro), com ingressos enviados por e-mail (MailDev)

> Nenhum recurso real da AWS é usado: tudo roda localmente. O Stripe é usado apenas em modo de teste e é opcional: sem chaves, o sistema usa um gateway de pagamento falso. Da mesma forma, sem uma chave do TMDB, é usada uma lista fixa de filmes.

> Este produto usa a API do TMDB, mas não é endossado nem certificado pelo TMDB.

## Documentação

Toda a documentação fica em [`docs/`](docs/README.md): requisitos, domínio, arquitetura, decisões (ADRs) e roadmap. O código e a documentação estão em inglês ([ADR 0018](docs/adr/0018-documentation-in-english.md)); a interface do produto está em português do Brasil.

## Status

✅ Fase 0 concluída: documentação e definição do projeto.

✅ Fase 1 concluída: domínio e casos de uso.

🚧 Em andamento: Fase 2, persistência e API ([roadmap](docs/09-roadmap.md)).
