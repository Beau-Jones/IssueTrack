
package com.issuetrack.backend.issue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIssueRequest(

        @NotBlank
        @Size(max = 200)
        String title,

        @Size(max = 2000)
        String description

) {
}
