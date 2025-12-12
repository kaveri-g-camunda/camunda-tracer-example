package com.example.test.traceability.jobworker;

import java.util.Map;
import java.util.concurrent.CompletionStage;

import com.example.test.traceability.TraceContextUtil;
import com.example.test.traceability.outbound.ReactiveExternalClient;
import io.opentelemetry.api.trace.SpanContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import reactor.core.publisher.Mono;


@Service
@Slf4j
public class OutboundServiceHelper {

    private final ReactiveExternalClient externalClient;

    public OutboundServiceHelper(ReactiveExternalClient externalClient) {
        this.externalClient = externalClient;
    }

    @JobWorker(type = "outboundServiceHelper", name = "outboundServiceHelper", autoComplete = false)
    public CompletionStage<Void> outboundServiceHelper(JobClient client, ActivatedJob job) {

        String customerId = (String) job.getVariablesAsMap().get("customerId");

        // Generate trace info
        SpanContext sc = TraceContextUtil.extractSpanContext(job.getVariablesAsMap());
        String traceparent = "00-" + sc.getTraceId() + "-" + sc.getSpanId() + "-01";
        log.info(" ****** Reactive Job Worker started ******* ");
            return externalClient.getCustomerInfo(customerId)
                        .contextWrite(ctx -> ctx.put("trace_id", sc.getTraceId())
                                .put("span_id", sc.getSpanId())
                                .put("traceparent", traceparent)
                        )
                        .flatMap(customerInfo ->
                                Mono.fromCompletionStage(
                                        client.newCompleteCommand(job)
                                                .variables(Map.of("customerInfo", customerInfo))
                                                .send()
                                ).doOnSuccess(ignored -> log.info("Reactive Job Worker completed")).then()
                        )
                        .onErrorResume(err ->
                                Mono.fromCompletionStage(
                                        client.newFailCommand(job)
                                                .retries(0)
                                                .errorMessage(err.getMessage())
                                                .send()
                                ).doOnSuccess(ignored -> log.info("Reactive Job Worker failed")).then()
                        ).toFuture();
    }
}
