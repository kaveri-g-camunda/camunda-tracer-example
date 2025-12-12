package com.example.test.traceability.jobworker;

import io.camunda.zeebe.client.api.response.ActivatedJob;
import io.camunda.zeebe.client.api.worker.JobClient;
import io.camunda.zeebe.spring.client.annotation.JobWorker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

@Service
@Slf4j
public class ProcessDocuments {

    @JobWorker(name = "processDocuments",autoComplete = false)
    public void processDocuments(final JobClient client, final ActivatedJob job) {

        Map<String, Object> variablesAsMap = job.getVariablesAsMap();
        //Example to print message uuid or message
        log.info("Message UUID : {}",variablesAsMap.get("orderId"));
        log.info("Message Body : {}",variablesAsMap.get("message"));

        variablesAsMap.put("Message Processed", true);
        //TO DO your message processing logic etc
        log.info("retry count : {}",job.getRetries());
        if(job.getRetries()<=1){
            log.info("Simulating successful processing on last retry");
//            throw new ZeebeBpmnError("ERROR_101","Simulated processing error to trigger BPMN Error Event", null);
            variablesAsMap.put("exhausted", true);
            client.newThrowErrorCommand(job)
                    .errorCode("ERROR_101")
                    .variables(variablesAsMap)
                    .errorMessage("Retries exhausted ")
                    .send().join();
            return;
        }
        if(job.getVariable("failProcessing") != null && (Boolean)job.getVariable("failProcessing")){
            client.newFailCommand(job.getKey())
                    .retries(job.getRetries() - 1)
                    .retryBackoff(Duration.ofSeconds(10))   // delay next retry by 10 seconds
                    .errorMessage("Upstream service unavailable")
                    .send()
                    .join();
//            throw new RuntimeException("Simulated processing failure");
        }
        //Complete the activity and move forward if all as expected
        client.newCompleteCommand(job)
                .variables(variablesAsMap)
                .send();
    }
}
