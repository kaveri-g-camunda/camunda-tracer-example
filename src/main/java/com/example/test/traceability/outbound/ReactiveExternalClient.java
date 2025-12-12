package com.example.test.traceability.outbound;

import com.example.test.traceability.model.CustomerInfo;import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
public class ReactiveExternalClient {

    private final WebClient webClient;

    public ReactiveExternalClient(WebClient webClient) {
        this.webClient = webClient;
    }

    public Mono<CustomerInfo> getCustomerInfo(String customerId) {
        CustomerInfo customerInfo = CustomerInfo.builder()
                .customerId(customerId)
                .firstName("John")
                .lastName("Doe").build();

        return Mono.deferContextual(ctx -> {
            String traceparent = ctx.getOrDefault("traceparent", "");
            return webClient.post()
                    .uri("http://localhost:8080/v1/api/notify-to-mobile")
                    .bodyValue(customerInfo)
                    .headers(headers -> {
                        if (!traceparent.isEmpty()) {
                            headers.set("traceparent", traceparent);
                        }
                    })
                    .retrieve()
                    .bodyToMono(CustomerInfo.class)
                    .thenReturn(customerInfo);
        });
    }
}