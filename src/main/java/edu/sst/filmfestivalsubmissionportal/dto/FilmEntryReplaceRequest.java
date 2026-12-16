package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record FilmEntryReplaceRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 4000) String synopsis,
        @NotNull @Size(max = 20) List<@NotBlank @Size(max = 60) String> tags,
        @NotNull @Positive Long ownerId
) {
}
