package edu.sst.filmfestivalsubmissionportal.controller;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPageResponse;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;

@Validated
@RestController
@RequestMapping("/api/listings")
public class FilmEntryController {

    private final FilmEntryService service;

    public FilmEntryController(FilmEntryService service) {
        this.service = service;
    }

    @InitBinder
    public void trimQueryStrings(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(false));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FilmEntryResponse create(@Valid @RequestBody FilmEntryCreateRequest request) {
        return service.create(request);
    }

    @GetMapping
    public FilmEntryPageResponse findAll(@RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findAll(page, size);
    }

    @GetMapping("/{id}")
    public FilmEntryResponse findById(@PathVariable @Positive Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public FilmEntryResponse replace(@PathVariable @Positive Long id,
            @Valid @RequestBody FilmEntryReplaceRequest request) {
        return service.replace(id, request);
    }

    @PatchMapping("/{id}")
    public FilmEntryResponse patch(@PathVariable @Positive Long id,
            @Valid @RequestBody FilmEntryPatchRequest request) {
        return service.patch(id, request);
    }

    @GetMapping("/search")
    public FilmEntryPageResponse searchByTag(@RequestParam @NotBlank @Size(min = 1, max = 40) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.searchByTag(tag, page, size);
    }

    @GetMapping("/by-owner/{ownerId}")
    public FilmEntryPageResponse findByOwnerId(@PathVariable @Positive Long ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return service.findByOwnerId(ownerId, page, size);
    }
}
