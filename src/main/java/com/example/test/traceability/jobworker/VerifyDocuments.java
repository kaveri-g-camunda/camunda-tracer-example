package com.example.test.traceability.jobworker;

import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;

@Service
@Slf4j
public class VerifyDocuments {
    @JobWorker(name = "verifyDocuments")
    public void verifyDocuments(final JobClient client, final ActivatedJob job) {

        Map<String, Object> variablesAsMap = job.getVariablesAsMap();
        variablesAsMap.put("Documents Verified", "true");
        variablesAsMap.put("verify", "true");
        client.newCompleteCommand(job.getKey())
                .variables(variablesAsMap)
                .send();
        log.info("Documents verified ---> {}", variablesAsMap);
    }
}
