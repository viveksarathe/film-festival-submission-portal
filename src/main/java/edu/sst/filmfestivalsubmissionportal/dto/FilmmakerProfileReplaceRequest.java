package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record FilmmakerProfileReplaceRequest(
        @NotNull @Size(min = 2, max = 100) String name,
        @NotNull @Email @Size(min = 1, max = 254) String email,
        @NotNull @Size(min = 5, max = 1000) String bio,
        @NotNull @Size(max = 10) List<@NotBlank @Size(min = 1, max = 40) String> tags
) {
    public FilmmakerProfileReplaceRequest {
        name = name == null ? null : name.strip();
        email = email == null ? null : email.strip();
        bio = bio == null ? null : bio.strip();
        tags = tags == null ? null : tags.stream().map(tag -> tag == null ? null : tag.strip()).toList();
    }
}
