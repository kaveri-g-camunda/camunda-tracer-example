# Camunda Traceability Example

> **Disclaimer**  
> This repository is a **sample test project** that illustrates an alternate way to trace Camunda process worker execution for traceability and is **not production‑grade code**.  
> Any issues, side effects, or problems caused by using these patterns are **your responsibility**.  
> It is **strongly recommended** to review, adapt, and thoroughly test everything in **your own environment** before using any of these ideas in production.

---

Spring Boot 3 / Camunda 8 sample showing how to preserve a single OpenTelemetry trace across the `test.bpmn` workflow, from the REST entry point to each job worker invocation.

## Table of contents
- Overview
- Technology stack
- BPMN flow (`'src/main/resources/bpmn/test.bpmn'`)
- Custom traceability design
- Key classes
- Configuration
- Running locally
- Starting the process
- Observability
- Project layout
- Testing
- Troubleshooting

## Overview
- `'TraceabilityController'` exposes `/v1/api/startinstance`, seeds `trace_id` and `span_id`, and launches BPMN process `traceability_test`.
- `TraceContextUtil`, `TracingAspect`, and `TraceVariableNames` persist and reuse IDs so every worker runs inside the same OpenTelemetry context.
- Service tasks delegate to workers under `'com.example.test.traceability.jobworker'`, while outbound HTTP calls propagate headers through `WebClientConfig`.

## Technology stack
- Java 23, Maven 3.9+
- Spring Boot 3.3.x, Spring AOP
- Camunda 8 Zeebe client
- OpenTelemetry SDK + OTLP exporter + Logback appender
- Micrometer / Prometheus for metrics

## BPMN flow (`'src/main/resources/bpmn/test.bpmn'`)
| Step | Element                           | Worker | Purpose | Trace behavior |
| --- |-----------------------------------| --- | --- | --- |
| 1 | Start Event `Modeler/Postman`     | Triggered by REST | Initializes process variables, `trace_id`, `span_id` | Context stored via `TraceContextUtil` |
| 2 | Service Task `Example Task`       | `ExampleTask` | Enriches payload and sets business data | `TracingAspect` resumes context |
| 3 | Service Task `Verify Documents`   | `VerifyDocuments` | Performs validation logic | Same trace, validation tags |
| 4 | Service Task `Approve Documents`  | `ApproveDocuments` | Simulates approval decision | Adds decision attributes |
| 5 | Service Task `Process Documents`  | `ProcessDocuments` + `OutboundServiceHelper` | Calls downstream systems via `ReactiveExternalClient` | Outbound client propagates trace headers |
| 6 | End Event `Application Completed` | — | Ends saga | Final span closes trace |

## Custom traceability design
- **`TraceContextUtil`**: extracts or creates `traceId/spanId`, stores them under names from `TraceVariableNames`, and bridges between Camunda variables and OpenTelemetry `Context`.
- **`TracingAspect`**: intercepts every `@JobWorker`, rebuilds the span context, updates MDC/logback, and ensures nested spans remain linked.
- **`TraceVariableNames`**: canonical keys (`trace_id`, `span_id`, `parent_span_id`, `applicationId`).
- **`logback-spring.xml`**: includes `OpenTelemetryAppender`, so logs emit IDs automatically.
- **`WebClientConfig` / `ReactiveExternalClient`**: registers instrumentation for outbound HTTP calls.

## Key classes
- `'TraceabilityApplication'`: Spring Boot entry point.
- `'TraceabilityController'`: REST controller for process start and callback simulation.
- `'jobworker/*.java'`: `ExampleTask`, `VerifyDocuments`, `ApproveDocuments`, `ProcessDocuments`, `OutboundServiceHelper`.
- `'model/CustomerInfo'`: payload schema used throughout the process.

## Configuration (`'src/main/resources/application.yaml'`)
| Property | Purpose |
| --- | --- |
| `camunda.client.mode` | `saas` or `selfManaged` |
| `camunda.client.zeebe.gatewayAddress` | Zeebe broker endpoint |
| `camunda.client.auth.*` | SaaS credentials |
| `otel.exporter.otlp.endpoint` | OTLP collector URL |
| `OTEL_RESOURCE_ATTRIBUTES` | `service.name=camunda-tracer-example` etc. |
| `management.endpoints.web.exposure.include` | Enable `health`, `info`, `prometheus` |
| `management.metrics.export.prometheus.enabled` | Prometheus scrape toggle |
| `server.port` / `spring.application.name` | Basic HTTP settings |

## Running locally
1. Install JDK 23 and Maven (or use `./mvnw`).
2. Provide Camunda 8 credentials or run a self-managed Zeebe stack.
3. Export OTel variables if you want traces (Tempo, Jaeger, etc.).
4. Build: `./mvnw clean verify`
5. Run: `./mvnw spring-boot:run`
6. Check health: `curl http://localhost:8080/actuator/health`

## Starting the process
- Endpoint: `POST /v1/api/startinstance`
- Variables auto-seeded: random `customerId`, fixed `trace_id/span_id` placeholders, `failProcessing=false`.
- Response: `ProcessInstanceEvent` containing the instance key.
- To simulate callbacks, use `POST /v1/api/notify-to-mobile` with a `CustomerInfo` payload; it echoes the data and logs with trace context.

## Observability
- **Traces**: OTLP exporter pushes spans per worker (`jobType`, `processDefinitionKey`, `customerId`).
- **Logs**: Logback appender writes `trace_id/span_id` to each line, simplifying correlation.
- **Metrics**: `/actuator/prometheus` exposes Micrometer metrics; Prometheus scrape ready.
- **Actuator**: `/actuator/health`, `/actuator/info`, `/actuator/metrics`.

## Project layout
```
camunda-tracer-example
├── pom.xml
├── src
│   ├── main
│   │   ├── java/com/example/test/traceability/...
│   │   └── resources (application.yaml, logback-spring.xml, bpmn/test.bpmn)
│   └── test/java/com/example/test/traceability/TraceabilityApplicationTests.java
└── README.md
```

## Testing
- Run `./mvnw test` to execute `'TraceabilityApplicationTests'`.

## Troubleshooting
- Workers idle: ensure BPMN job type matches each `@JobWorker(type = "...")` and the app is connected to Zeebe.
- Missing traces: verify OTLP endpoint, credentials, and that env vars are set before startup.
- Zeebe auth errors: double-check `camunda.client.*` settings and network reachability.
- Mismatched variables: confirm `trace_id`/`span_id` casing aligns with `TraceVariableNames` across workers.