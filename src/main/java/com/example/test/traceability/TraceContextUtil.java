package com.example.test.traceability;

import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.sdk.trace.IdGenerator;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
public class TraceContextUtil {

    public static SpanContext extractSpanContext(Map<String, Object> vars) {

        String traceId = (String) vars.get(TraceVariableNames.TRACE_ID);
        String parentSpanId = (String) vars.get(TraceVariableNames.PARENT_SPAN_ID);
        log.info("Extracted traceId={} parentSpanId={}", traceId, parentSpanId);
        if (traceId == null) return SpanContext.getInvalid();

        // If first worker and no parent span exists, create a fake root parent-span
        if (parentSpanId == null) parentSpanId = IdGenerator.random().generateSpanId();;

        return SpanContext.createFromRemoteParent(
                traceId,
                parentSpanId,
                TraceFlags.getDefault(),
                TraceState.getDefault()
        );
    }
}

