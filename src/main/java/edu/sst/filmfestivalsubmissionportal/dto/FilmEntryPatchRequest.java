package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.*;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

public class FilmEntryPatchRequest {
    @Size(min = 2, max = 100)
    private String title;

    @Size(min = 5, max = 1000)
    private String synopsis;

    @Size(max = 10)
    private List<@NotBlank @Size(min = 1, max = 40) String> tags;

    @Positive
    private Long ownerId;

    public FilmEntryPatchRequest() {}

    public String title() { return title; }

    @JsonSetter(value = "title", nulls = Nulls.FAIL)
    public void setTitle(String title) {
        this.title = title == null ? null : title.strip();
    }

    public String synopsis() { return synopsis; }

    @JsonSetter(value = "synopsis", nulls = Nulls.FAIL)
    public void setSynopsis(String synopsis) {
        this.synopsis = synopsis == null ? null : synopsis.strip();
    }

    public List<String> tags() { return tags; }

    @JsonSetter(value = "tags", nulls = Nulls.FAIL)
    public void setTags(List<String> tags) {
        this.tags = tags == null ? null : tags.stream().map(tag -> tag == null ? null : tag.strip()).toList();
    }

    public Long ownerId() { return ownerId; }

    @JsonSetter(value = "ownerId", nulls = Nulls.FAIL)
    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

}
