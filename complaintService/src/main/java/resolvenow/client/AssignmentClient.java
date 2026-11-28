package resolvenow.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "assignmentService", contextId = "assignmentTriggerClient",
        fallback = AssignmentClientFallback.class)
public interface AssignmentClient {

    @PostMapping("/api/assignments")
    void triggerAssignment(@RequestBody AssignmentTriggerRequest request);

    @DeleteMapping("/api/assignments/{complaintId}/cancel")
    void cancelAssignment(@PathVariable("complaintId") Long complaintId);

    record AssignmentTriggerRequest(Long complaintId, String category, Long userId) {}
}