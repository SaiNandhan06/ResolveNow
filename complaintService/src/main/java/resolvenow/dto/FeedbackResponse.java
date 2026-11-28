package resolvenow.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class FeedbackResponse {
    private Long feedbackId;
    private Long complaintId;
    private Long userId;
    private int rating;
    private String comments;
    private LocalDateTime submittedAt;
}
