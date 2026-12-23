package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record FilmEntryReplaceRequest(
        @NotNull @Size(min = 2, max = 100) String title,
        @NotNull @Size(min = 5, max = 1000) String synopsis,
        @NotNull @Size(max = 10) List<@NotBlank @Size(min = 1, max = 40) String> tags,
        @NotNull @Positive Long ownerId
) {
    public FilmEntryReplaceRequest {
        title = title == null ? null : title.strip();
        synopsis = synopsis == null ? null : synopsis.strip();
        tags = tags == null ? null : tags.stream().map(tag -> tag == null ? null : tag.strip()).toList();
    }
}
