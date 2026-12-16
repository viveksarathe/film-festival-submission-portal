package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record FilmEntryPatchRequest(
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 160) String title,
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 4000) String synopsis,
        @Size(max = 20) List<@NotBlank @Size(max = 60) String> tags,
        @Positive Long ownerId
) {
}
