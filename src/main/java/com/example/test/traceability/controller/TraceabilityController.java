package com.example.test.traceability.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.example.test.traceability.model.CustomerInfo;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import io.camunda.zeebe.client.ZeebeClient;

@RestController
@RequestMapping("/v1/api")
@Slf4j
public class TraceabilityController {

    @Autowired
    private ZeebeClient client;

    @PostMapping("/startinstance")
    public ProcessInstanceEvent startInstance() {
        log.info("Starting instance");
        Map<String, Object> variables = new HashMap<>();
        variables.put("customerId", UUID.randomUUID().toString());
        variables.put("trace_id", "0cd6ceaf2b69084ccc1f7e7281a28828");
        variables.put("span_id", "e793f8179280ff31");
        variables.put("failProcessing", "false");

        final ProcessInstanceEvent processInstance = client
                .newCreateInstanceCommand()
                .bpmnProcessId("traceability_test")
                .latestVersion()
                .variables(variables)
                .send()
                .join();
        return processInstance;
    }

    @PostMapping("/notify-to-mobile")
    public CustomerInfo notifyMobile(@RequestBody CustomerInfo customerInfo) {
        log.info("Received notification info: {}", customerInfo);
        return customerInfo;
    }
}
