package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.*;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

public class FilmmakerProfilePatchRequest {
    @Size(min = 2, max = 100)
    private String name;

    @Email @Size(min = 1, max = 254)
    private String email;

    @Size(min = 5, max = 1000)
    private String bio;

    @Size(max = 10)
    private List<@NotBlank @Size(min = 1, max = 40) String> tags;

    public FilmmakerProfilePatchRequest() {}

    public String name() { return name; }

    @JsonSetter(value = "name", nulls = Nulls.FAIL)
    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }

    public String email() { return email; }

    @JsonSetter(value = "email", nulls = Nulls.FAIL)
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }

    public String bio() { return bio; }

    @JsonSetter(value = "bio", nulls = Nulls.FAIL)
    public void setBio(String bio) {
        this.bio = bio == null ? null : bio.strip();
    }

    public List<String> tags() { return tags; }

    @JsonSetter(value = "tags", nulls = Nulls.FAIL)
    public void setTags(List<String> tags) {
        this.tags = tags == null ? null : tags.stream().map(tag -> tag == null ? null : tag.strip()).toList();
    }

}
