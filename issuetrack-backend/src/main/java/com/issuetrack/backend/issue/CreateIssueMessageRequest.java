
package com.issuetrack.backend.issue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIssueMessageRequest(

        @NotBlank
        @Size(max = 2000)
        String content

) {
}
