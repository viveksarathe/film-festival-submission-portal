package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.validation.Validator;
import edu.sst.filmfestivalsubmissionportal.exception.*;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class FilmmakerProfileService {

    private final Validator validator;
    private final FilmmakerProfileRepository profiles;

    public FilmmakerProfileService(FilmmakerProfileRepository profiles, Validator validator) {
        this.profiles = profiles;
        this.validator = validator;
    }

    @Transactional
    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        Requests.validate(validator, request);
        String email = normalizeEmail(request.email());
        checkEmailAvailable(email, null);
        FilmmakerProfile profile = new FilmmakerProfile(request.name().strip(), email,
                request.bio().strip(), Tags.normalize(request.tags()));
        return toResponse(save(profile));
    }

    public FilmmakerProfilePageResponse findAll(int page, int size) {
        return FilmmakerProfilePageResponse.from(Requests.query(page, size, profiles::findAll).map(this::toResponse));
    }

    public FilmmakerProfileResponse findById(Long id) {
        return toResponse(requireProfile(id));
    }

    @Transactional
    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        Requests.validate(validator, request);
        FilmmakerProfile profile = requireProfile(id);
        String email = normalizeEmail(request.email());
        checkEmailAvailable(email, id);
        profile.update(request.name().strip(), email, request.bio().strip(), Tags.normalize(request.tags()));
        return toResponse(save(profile));
    }

    @Transactional
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        Requests.validate(validator, request);
        FilmmakerProfile profile = requireProfile(id);
        String email = profile.getEmail();
        if (request.email() != null) {
            email = normalizeEmail(request.email());
            checkEmailAvailable(email, id);
        }

        profile.update(
                request.name() == null ? profile.getName() : request.name().strip(),
                email,
                request.bio() == null ? profile.getBio() : request.bio().strip(),
                request.tags() == null ? profile.getTags() : Tags.normalize(request.tags()));
        return toResponse(save(profile));
    }

    public FilmmakerProfilePageResponse searchByTag(String tag, int page, int size) {
        return FilmmakerProfilePageResponse.from(Requests.query(page, size, pageable -> profiles.findDistinctByTag(Requests.tag(tag), pageable)).map(this::toResponse));
    }

    FilmmakerProfile requireProfile(Long id) {
        Requests.id(id);
        return profiles.findById(id)
                .orElseThrow(() -> new FilmmakerProfileNotFoundException("Filmmaker profile not found: " + id));
    }

    private void checkEmailAvailable(String email, Long currentId) {
        profiles.findByEmailIgnoreCase(email)
                .filter(profile -> !profile.getId().equals(currentId))
                .ifPresent(profile -> {
                    throw duplicateEmail();
                });
    }

    private FilmmakerProfile save(FilmmakerProfile profile) {
        try {
            return profiles.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            // The database also enforces uniqueness when concurrent requests pass the availability check.
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && "23505".equals(violation.getSQLState())) {
                throw duplicateEmail();
            }
            throw ex;
        }
    }

    private String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }

    private DuplicateFilmmakerProfileEmailException duplicateEmail() {
        return new DuplicateFilmmakerProfileEmailException("Contact email is already in use");
    }

    private FilmmakerProfileResponse toResponse(FilmmakerProfile profile) {
        return new FilmmakerProfileResponse(
                profile.getId(), profile.getName(), profile.getEmail(), profile.getBio(),
                profile.getTags().stream().sorted().toList());
    }
}
