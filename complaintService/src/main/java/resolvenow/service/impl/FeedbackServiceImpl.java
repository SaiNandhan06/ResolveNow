package resolvenow.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import resolvenow.client.CancellationClient;
import resolvenow.client.NotificationClient;
import resolvenow.client.NotificationClient.NotificationCreateRequest;
import resolvenow.dto.FeedbackRequest;
import resolvenow.dto.FeedbackResponse;
import resolvenow.model.Complaint;
import resolvenow.model.ComplaintFeedback;
import resolvenow.repo.ComplaintFeedbackRepository;
import resolvenow.repo.ComplaintRepository;
import resolvenow.service.FeedbackService;

import java.time.LocalDateTime;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeedbackServiceImpl implements FeedbackService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintFeedbackRepository feedbackRepository;
    private final NotificationClient notificationClient;
    private final CancellationClient cancellationClient;

    // ── Feedback submission ───────────────────────────────────────────────────

    @Override
    public FeedbackResponse submitFeedback(Long complaintId, Long userId, FeedbackRequest request) {
        Complaint complaint = findComplaintOrThrow(complaintId);

        // Only the customer who raised the complaint can submit feedback
        if (!complaint.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the customer who raised this complaint can submit feedback");
        }

        // Feedback is only allowed after the complaint is CLOSED
        if (!"CLOSED".equals(complaint.getStatus())) {
            throw new IllegalArgumentException(
                    "Feedback can only be submitted for complaints with status CLOSED. " +
                    "Current status: " + complaint.getStatus());
        }

        // Prevent duplicate feedback submissions
        if (feedbackRepository.existsByComplaintId(complaintId)) {
            throw new IllegalArgumentException(
                    "Feedback has already been submitted for complaint #" + complaintId);
        }

        ComplaintFeedback feedback = ComplaintFeedback.builder()
                .complaintId(complaintId)
                .userId(userId)
                .rating(request.getRating())
                .comments(request.getComments())
                .build();

        feedback = feedbackRepository.save(feedback);
        log.info("Feedback submitted for complaint #{} by user {} — rating: {}",
                complaintId, userId, request.getRating());

        // If rating is poor (1 or 2), notify the user that it has been flagged for review
        if (request.getRating() <= 2) {
            notificationClient.create(new NotificationCreateRequest(
                    userId, complaintId,
                    "Thank you for your feedback. Your rating (" + request.getRating() +
                    "/5) has been flagged for quality review by our supervisors."));
        }

        return toResponse(feedback);
    }

    // ── Feedback retrieval ────────────────────────────────────────────────────

    @Override
    public FeedbackResponse getFeedback(Long complaintId, Long userId, String role) {
        Complaint complaint = findComplaintOrThrow(complaintId);

        // Customers can only view their own complaint's feedback
        if ("CUSTOMER".equals(role) && !complaint.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only view feedback for your own complaints");
        }

        ComplaintFeedback feedback = feedbackRepository.findByComplaintId(complaintId)
                .orElseThrow(() -> new NoSuchElementException(
                        "No feedback found for complaint #" + complaintId));

        return toResponse(feedback);
    }

    // ── Complaint cancellation (soft-delete, sets status = CANCELLED) ─────────

    @Override
    public void cancelComplaint(Long complaintId, Long userId) {
        Complaint complaint = findComplaintOrThrow(complaintId);

        // Only the customer who raised it can cancel
        if (!complaint.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You can only cancel your own complaints");
        }

        // Can only cancel if still OPEN or ASSIGNED (not in-progress or resolved)
        String currentStatus = complaint.getStatus();
        if (!("OPEN".equals(currentStatus) || "ASSIGNED".equals(currentStatus))) {
            throw new IllegalArgumentException(
                    "Only complaints with status OPEN or ASSIGNED can be cancelled. " +
                    "Current status: " + currentStatus);
        }

        complaint.setStatus("CANCELLED");
        complaint.setUpdatedAt(LocalDateTime.now());
        complaintRepository.save(complaint);

        log.info("Complaint #{} cancelled by user {}", complaintId, userId);

        // Tell assignmentService to close the active assignment for this complaint
        cancellationClient.cancelAssignment(complaintId);

        // Notify the user that the cancellation was successful
        notificationClient.create(new NotificationCreateRequest(
                userId, complaintId,
                "Your complaint #" + complaintId + " has been successfully cancelled."));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Complaint findComplaintOrThrow(Long complaintId) {
        return complaintRepository.findById(complaintId)
                .orElseThrow(() -> new NoSuchElementException("Complaint not found: " + complaintId));
    }

    private FeedbackResponse toResponse(ComplaintFeedback f) {
        return FeedbackResponse.builder()
                .feedbackId(f.getFeedbackId())
                .complaintId(f.getComplaintId())
                .userId(f.getUserId())
                .rating(f.getRating())
                .comments(f.getComments())
                .submittedAt(f.getSubmittedAt())
                .build();
    }
}
