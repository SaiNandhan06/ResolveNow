package resolvenow.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Customer satisfaction (CSAT) feedback submitted after a complaint is CLOSED.
 * One feedback record per complaint — enforced by the unique constraint on complaint_id.
 */
@Entity
@Table(name = "complaint_feedback",
        uniqueConstraints = @UniqueConstraint(columnNames = "complaint_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ComplaintFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long feedbackId;

    /** The complaint this feedback belongs to */
    @Column(name = "complaint_id", nullable = false, unique = true)
    private Long complaintId;

    /** Customer who submitted the feedback */
    private Long userId;

    /** 1 (terrible) – 5 (excellent) */
    private int rating;

    @Column(columnDefinition = "TEXT")
    private String comments;

    @Builder.Default
    private LocalDateTime submittedAt = LocalDateTime.now();
}
