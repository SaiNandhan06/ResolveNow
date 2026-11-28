package resolvenow.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Internal Feign call to assignmentService — closes the active assignment
 * when a customer cancels their complaint.
 */
@FeignClient(name = "assignmentService", contextId = "cancellationClient",
        fallback = CancellationClientFallback.class)
public interface CancellationClient {

    @DeleteMapping("/api/assignments/{complaintId}/cancel")
    void cancelAssignment(@PathVariable("complaintId") Long complaintId);
}
