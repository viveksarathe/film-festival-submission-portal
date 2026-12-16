package edu.sst.filmfestivalsubmissionportal.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

final class Tags {

    private Tags() {
    }

    static Set<String> normalize(List<String> tags) {
        return tags.stream()
                .map(tag -> tag.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }
}
