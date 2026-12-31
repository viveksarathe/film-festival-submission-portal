package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;
import org.springframework.data.domain.Page;

public record FilmmakerProfilePageResponse(
        List<FilmmakerProfileResponse> content, int page, int size,
        long totalElements, int totalPages, boolean first, boolean last
) {
    public static FilmmakerProfilePageResponse from(Page<FilmmakerProfileResponse> result) {
        boolean empty = result.getTotalElements() == 0;
        return new FilmmakerProfilePageResponse(result.getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages(),
                empty || result.isFirst(), empty || result.isLast());
    }
}
