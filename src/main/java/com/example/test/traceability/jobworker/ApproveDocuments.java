package com.example.test.traceability.jobworker;

import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class ApproveDocuments {
    @JobWorker(name = "approveDocuments", autoComplete = false)
    public void approveDocuments(final JobClient client, final ActivatedJob job) {

        Map<String, Object> variablesAsMap = job.getVariablesAsMap();
        variablesAsMap.put("Unhandled exception received", "true");
        log.info("ApproveDocuments unhandled exception ---> {}", variablesAsMap);
        //To Do your business logic
        client.newCompleteCommand(job.getKey())
                .variables(variablesAsMap)
                .send();
    }
}
