package resolvenow.repo;

import resolvenow.model.ComplaintFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ComplaintFeedbackRepository extends JpaRepository<ComplaintFeedback, Long> {

    /** Find feedback for a specific complaint */
    Optional<ComplaintFeedback> findByComplaintId(Long complaintId);

    /** Check if feedback has already been submitted for a complaint */
    boolean existsByComplaintId(Long complaintId);
}
