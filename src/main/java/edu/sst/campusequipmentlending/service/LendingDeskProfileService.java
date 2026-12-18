package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String email = request.email().trim();
        if (profileRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists");
        }

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setSummary(request.summary().trim());
        profile.setTags(normalizeTags(request.tags()));

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        LendingDeskProfile profile = getProfileOrThrow(id);
        return toResponse(profile);
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = getProfileOrThrow(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setSummary(request.summary().trim());
        profile.setTags(normalizeTags(request.tags()));

        return toResponse(profileRepository.save(profile));
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfileOrThrow(id);

        if (request.name() != null) {
            String name = requireNonBlank(request.name(), "name");
            profile.setName(name);
        }
        if (request.email() != null) {
            String email = requireNonBlank(request.email(), "email");
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.summary() != null) {
            String summary = requireNonBlank(request.summary(), "summary");
            profile.setSummary(summary);
        }
        if (request.tags() != null) {
            if (request.tags().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags must not be empty");
            }
            profile.setTags(normalizeTags(request.tags()));
        }

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        String normalizedTag = requireNonBlank(tag, "tag");
        return profileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private LendingDeskProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Lending desk profile not found: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists");
                });
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        return value.trim();
    }

    private Set<String> normalizeTags(Set<String> tags) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : tags) {
            normalized.add(requireNonBlank(tag, "tag"));
        }
        return normalized;
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getSummary(),
                Set.copyOf(profile.getTags()));
    }
}
