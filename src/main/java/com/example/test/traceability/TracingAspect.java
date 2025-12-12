package com.example.test.traceability;

import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.util.Map;

@Aspect
@Component
@Slf4j
public class TracingAspect {

    private final Tracer tracer;

    public TracingAspect(OpenTelemetry openTelemetry) {
        // Inject the actual SDK tracer, not the global one
        this.tracer = openTelemetry.getTracer("camunda-8-jobworker");
    }

    @Around("@annotation(io.camunda.zeebe.spring.client.annotation.JobWorker)")
    public Object traceJobWorker(ProceedingJoinPoint joinPoint) throws Throwable {
        log.info("Tracer class = {}", tracer.getClass());
        Map<String, Object> vars = null;
        ActivatedJob job = null;
        for (Object arg : joinPoint.getArgs()) {
            if (arg instanceof ActivatedJob) {
                job = (ActivatedJob) arg;
                log.info("Tracing ActivatedJob with key={}, type={}", job.getKey(), job.getType());
                vars = job.getVariablesAsMap();
                break;
            }
        }

        SpanContext parent = TraceContextUtil.extractSpanContext(vars);

        // Always creates a fresh real SDK span
        Span span = tracer.spanBuilder("jobworker-" + job.getType())
                .setSpanKind(SpanKind.INTERNAL)
                .setParent(Context.current().with(Span.wrap(parent)))
                .startSpan();

        try (Scope scope = span.makeCurrent()) {

            // This will NOW be a real traceId
            String traceId = span.getSpanContext().getTraceId();
            String spanId = span.getSpanContext().getSpanId();

            MDC.put("trace_id", traceId);
            MDC.put("span_id", spanId);

            log.info("Starting JobWorker with traceId={} spanId={}", traceId, spanId);

            Object result = joinPoint.proceed();

            return result;

        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
            MDC.clear();
        }
    }
}



