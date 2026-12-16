package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FilmEntryService {

    private final FilmEntryRepository entries;
    private final FilmmakerProfileService profiles;

    public FilmEntryService(FilmEntryRepository entries, FilmmakerProfileService profiles) {
        this.entries = entries;
        this.profiles = profiles;
    }

    @Transactional
    public FilmEntryResponse create(FilmEntryCreateRequest request) {
        FilmmakerProfile owner = profiles.requireProfile(request.ownerId());
        FilmEntry entry = new FilmEntry(request.title().strip(), request.synopsis().strip(),
                Tags.normalize(request.tags()), owner);
        return toResponse(entries.save(entry));
    }

    public List<FilmEntryResponse> findAll() {
        return entries.findAll().stream().map(this::toResponse).toList();
    }

    public FilmEntryResponse findById(Long id) {
        return toResponse(requireEntry(id));
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        FilmEntry entry = requireEntry(id);
        FilmmakerProfile owner = profiles.requireProfile(request.ownerId());
        entry.update(request.title().strip(), request.synopsis().strip(), Tags.normalize(request.tags()), owner);
        return toResponse(entry);
    }

    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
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

    public List<FilmEntryResponse> searchByTag(String tag) {
        return entries.findDistinctByTag(tag.strip()).stream().map(this::toResponse).toList();
    }

    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        profiles.requireProfile(ownerId);
        return entries.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private FilmEntry requireEntry(Long id) {
        return entries.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Film entry not found"));
    }

    private FilmEntryResponse toResponse(FilmEntry entry) {
        return new FilmEntryResponse(entry.getId(), entry.getTitle(), entry.getSynopsis(),
                entry.getTags().stream().sorted().toList(), entry.getOwner().getId());
    }
}
