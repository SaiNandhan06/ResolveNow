package resolvenow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReopenRequest {
    /** Optional explanation for why the complaint is being reopened */
    private String reason;
}
