package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** PUT body: the full editable state, so all fields are required. */
public record OrganizerProfileReplaceRequest(
        @NotBlank @Size(max = 150) String organizationName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 2000) String mission,
        @NotEmpty List<@NotBlank @Size(max = 50) String> causes
) {
}
