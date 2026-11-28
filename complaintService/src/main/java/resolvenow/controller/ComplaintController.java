package resolvenow.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import resolvenow.dto.ComplaintRequest;
import resolvenow.dto.ComplaintResponse;
import resolvenow.dto.FeedbackRequest;
import resolvenow.dto.FeedbackResponse;
import resolvenow.dto.ReopenRequest;
import resolvenow.service.ComplaintService;
import resolvenow.service.FeedbackService;

import java.util.List;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;
    private final FeedbackService feedbackService;

    @Autowired
    public ComplaintController(ComplaintService complaintService, FeedbackService feedbackService) {
        this.complaintService = complaintService;
        this.feedbackService = feedbackService;
    }

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
        this.feedbackService = null;
    }

    @Value("${internal.service.token}")
    private String internalToken;

    /** Customer: raise a new complaint */
    @PostMapping
    public ResponseEntity<ComplaintResponse> create(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody ComplaintRequest request) {
        requireRole(role, "CUSTOMER");
        return ResponseEntity.ok(complaintService.createComplaint(userId, request));
    }

    /** Any authenticated user: get a single complaint by ID */
    @GetMapping("/{id}")
    public ResponseEntity<ComplaintResponse> getById(@PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        return ResponseEntity.ok("CUSTOMER".equals(role)
                ? complaintService.getComplaintForUser(id, userId)
                : complaintService.getComplaint(id));
    }

    /** Customer: list all their own complaints */
    @GetMapping("/my")
    public ResponseEntity<List<ComplaintResponse>> getMy(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        requireRole(role, "CUSTOMER");
        return ResponseEntity.ok(complaintService.getMyComplaints(userId));
    }

    /** Customer: manually escalate a ticket */
    @PutMapping("/{id}/escalate")
    public ResponseEntity<ComplaintResponse> escalate(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        requireRole(role, "CUSTOMER");
        return ResponseEntity.ok(complaintService.escalate(id, userId));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<ComplaintResponse> close(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        requireRole(role, "CUSTOMER");
        return ResponseEntity.ok(complaintService.close(id, userId));
    }

    /** Customer: re-open a RESOLVED or CLOSED complaint with optional dispute reason */
    @PostMapping("/{id}/reopen")
    public ResponseEntity<ComplaintResponse> reopen(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @RequestBody(required = false) ReopenRequest request) {
        requireRole(role, "CUSTOMER");
        String reason = (request != null) ? request.getReason() : null;
        return ResponseEntity.ok(complaintService.reopen(id, userId, reason));
    }

    /**
     * Internal — called by assignmentService via Feign to update status
     * (ASSIGNED / IN_PROGRESS / RESOLVED / ESCALATED).
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<ComplaintResponse> updateStatus(
            @PathVariable Long id, @RequestParam String status,
            @RequestHeader(value = "X-Internal-Token", required = false) String token) {
        if (!internalToken.equals(token)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Internal endpoint");
        }
        return ResponseEntity.ok(complaintService.updateStatus(id, status));
    }

    private void requireRole(String actual, String expected) {
        if (!expected.equals(actual)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Role is not allowed");
        }
    }

    // ── Feedback (CSAT) endpoints ─────────────────────────────────────────────

    /**
     * Customer submits CSAT feedback (1–5 rating + optional comment)
     * after their complaint is CLOSED.
     */
    @PostMapping("/{id}/feedback")
    public ResponseEntity<FeedbackResponse> submitFeedback(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody FeedbackRequest request) {
        requireRole(role, "CUSTOMER");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.submitFeedback(id, userId, request));
    }

    /**
     * View the feedback record for a specific complaint.
     * Customers can only view their own. Agents/Supervisors/Admin can view any.
     */
    @GetMapping("/{id}/feedback")
    public ResponseEntity<FeedbackResponse> getFeedback(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        return ResponseEntity.ok(feedbackService.getFeedback(id, userId, role));
    }

    // ── Complaint cancellation (DELETE) ───────────────────────────────────────

    /**
     * Customer cancels their own complaint while it is still OPEN or ASSIGNED.
     * Sets status to CANCELLED and notifies the customer via notification service.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role) {
        requireRole(role, "CUSTOMER");
        feedbackService.cancelComplaint(id, userId);
        return ResponseEntity.noContent().build();
    }
}