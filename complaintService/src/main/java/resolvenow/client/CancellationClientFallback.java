package resolvenow.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class CancellationClientFallback implements CancellationClient {
    @Override
    public void cancelAssignment(Long complaintId) {
        log.error("assignmentService unavailable — assignment for complaint #{} " +
                "could not be closed on cancellation; will remain until manually resolved.", complaintId);
    }
}
