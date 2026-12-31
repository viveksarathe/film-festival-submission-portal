package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.exception.InvalidRequestException;
import jakarta.validation.Validator;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Sort;

final class Requests {
    private Requests() {}

    static void validate(Validator validator, Object request) {
        if (request == null) throw new InvalidRequestException("Request body is required");
        var violations = validator.validate(request);
        if (!violations.isEmpty()) {
            var violation = violations.iterator().next();
            throw new InvalidRequestException(violation.getPropertyPath() + ": " + violation.getMessage());
        }
    }

    static void id(Long id) {
        if (id == null || id <= 0) throw new InvalidRequestException("ID must be positive");
    }

    static PageRequest page(int page, int size) {
        if (page < 0 || size < 1 || size > 100)
            throw new InvalidRequestException("Page must be nonnegative and size must be between 1 and 100");
        return PageRequest.of(page, size, Sort.by("id").ascending());
    }

    // JPA accepts only int offsets. For an enormous page, read the total without
    // asking the provider to apply an unrepresentable offset.
    static <T> Page<T> query(int page, int size, Function<Pageable, Page<T>> query) {
        PageRequest requested = page(page, size);
        if (requested.getOffset() <= Integer.MAX_VALUE) return query.apply(requested);
        long total = query.apply(PageRequest.of(0, 1, requested.getSort())).getTotalElements();
        if (requested.getOffset() >= total) return new PageImpl<>(List.of(), requested, total);
        throw new InvalidRequestException("Requested offset exceeds the database limit");
    }

    static String tag(String tag) {
        if (tag == null || tag.isBlank() || tag.strip().length() > 40)
            throw new InvalidRequestException("Tag must be between 1 and 40 characters");
        return tag.strip();
    }
}
