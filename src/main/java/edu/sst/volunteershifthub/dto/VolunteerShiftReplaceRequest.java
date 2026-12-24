package edu.sst.volunteershifthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** PUT body: the full editable state, so all fields are required. */
public record VolunteerShiftReplaceRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotEmpty List<@NotBlank @Size(max = 50) String> tags,
        @NotNull Long ownerId
) {
}
