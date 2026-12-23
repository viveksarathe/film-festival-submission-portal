package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import jakarta.validation.Validator;
import edu.sst.filmfestivalsubmissionportal.exception.*;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional(readOnly = true)
public class FilmEntryService {

    private final Validator validator;
    private final FilmEntryRepository entries;
    private final FilmmakerProfileService profiles;

    public FilmEntryService(FilmEntryRepository entries, FilmmakerProfileService profiles, Validator validator) {
        this.entries = entries;
        this.profiles = profiles;
        this.validator = validator;
    }

    @Transactional
    public FilmEntryResponse create(FilmEntryCreateRequest request) {
        Requests.validate(validator, request);
        FilmmakerProfile owner = profiles.requireProfile(request.ownerId());
        FilmEntry entry = new FilmEntry(request.title().strip(), request.synopsis().strip(),
                Tags.normalize(request.tags()), owner);
        return toResponse(entries.save(entry));
    }

    public FilmEntryPageResponse findAll(int page, int size) {
        return FilmEntryPageResponse.from(Requests.query(page, size, entries::findAll).map(this::toResponse));
    }

    public FilmEntryResponse findById(Long id) {
        return toResponse(requireEntry(id));
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        Requests.validate(validator, request);
        FilmEntry entry = requireEntry(id);
        FilmmakerProfile owner = profiles.requireProfile(request.ownerId());
        entry.update(request.title().strip(), request.synopsis().strip(), Tags.normalize(request.tags()), owner);
        return toResponse(entry);
    }

    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        Requests.validate(validator, request);
        FilmEntry entry = requireEntry(id);
        FilmmakerProfile owner = request.ownerId() == null
                ? entry.getOwner()
                : profiles.requireProfile(request.ownerId());
        entry.update(
                request.title() == null ? entry.getTitle() : request.title().strip(),
                request.synopsis() == null ? entry.getSynopsis() : request.synopsis().strip(),
                request.tags() == null ? entry.getTags() : Tags.normalize(request.tags()),
                owner);
        return toResponse(entry);
    }

    public FilmEntryPageResponse searchByTag(String tag, int page, int size) {
        return FilmEntryPageResponse.from(Requests.query(page, size, pageable -> entries.findDistinctByTag(Requests.tag(tag), pageable)).map(this::toResponse));
    }

    public FilmEntryPageResponse findByOwnerId(Long ownerId, int page, int size) {
        profiles.requireProfile(ownerId);
        return FilmEntryPageResponse.from(Requests.query(page, size, pageable -> entries.findByOwner_Id(ownerId, pageable)).map(this::toResponse));
    }

    private FilmEntry requireEntry(Long id) {
        Requests.id(id);
        return entries.findById(id)
                .orElseThrow(() -> new FilmEntryNotFoundException("Film entry not found: " + id));
    }

    private FilmEntryResponse toResponse(FilmEntry entry) {
        return new FilmEntryResponse(entry.getId(), entry.getTitle(), entry.getSynopsis(),
                entry.getTags().stream().sorted().toList(), entry.getOwner().getId());
    }
}
