package resolvenow.service;

import resolvenow.dto.FeedbackRequest;
import resolvenow.dto.FeedbackResponse;

public interface FeedbackService {

    /** Customer submits CSAT rating after complaint is CLOSED */
    FeedbackResponse submitFeedback(Long complaintId, Long userId, FeedbackRequest request);

    /** Anyone can view feedback for a specific complaint */
    FeedbackResponse getFeedback(Long complaintId, Long userId, String role);

    /** Customer cancels (soft-deletes) their own complaint if it's OPEN or ASSIGNED */
    void cancelComplaint(Long complaintId, Long userId);
}
