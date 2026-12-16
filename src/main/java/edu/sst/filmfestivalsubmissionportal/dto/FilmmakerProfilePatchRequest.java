package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record FilmmakerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 120) String name,
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Email @Size(max = 254) String email,
        @Pattern(regexp = "(?s).*\\P{javaWhitespace}.*") @Size(max = 2000) String bio,
        @Size(max = 20) List<@NotBlank @Size(max = 60) String> tags
) {
}
