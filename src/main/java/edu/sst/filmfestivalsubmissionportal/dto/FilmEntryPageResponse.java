package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record FilmEntryPageResponse(
        List<FilmEntryResponse> content, int page, int size,
        long totalElements, int totalPages, boolean first, boolean last
) {
    public static FilmEntryPageResponse from(Page<FilmEntryResponse> result) {
        boolean empty = result.getTotalElements() == 0;
        return new FilmEntryPageResponse(result.getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages(),
                empty || result.isFirst(), empty || result.isLast());
    }
}
