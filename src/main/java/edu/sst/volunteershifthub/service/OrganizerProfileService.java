package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class OrganizerProfileService {

    private final OrganizerProfileRepository repository;

    public OrganizerProfileService(OrganizerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        checkEmailAvailable(email, null);

        OrganizerProfile profile = new OrganizerProfile();
        profile.setOrganizationName(request.organizationName().trim());
        profile.setEmail(email);
        profile.setMission(request.mission().trim());
        profile.setCauses(Tags.clean(request.causes()));
        return save(profile);
    }

    public List<OrganizerProfileResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        checkEmailAvailable(email, id);

        profile.setOrganizationName(request.organizationName().trim());
        profile.setEmail(email);
        profile.setMission(request.mission().trim());
        profile.setCauses(Tags.clean(request.causes()));
        return save(profile);
    }

    @Transactional
    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile profile = getProfile(id);

        // Check the email before changing the entity, so the lookup never sees a half-applied update
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            checkEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.organizationName() != null) {
            profile.setOrganizationName(request.organizationName().trim());
        }
        if (request.mission() != null) {
            profile.setMission(request.mission().trim());
        }
        if (request.causes() != null) {
            profile.setCauses(Tags.clean(request.causes()));
        }
        return save(profile);
    }

    public List<OrganizerProfileResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(Tags.searchTerm(tag)).stream().map(this::toResponse).toList();
    }

    private OrganizerProfile getProfile(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile " + id + " not found"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** A profile may keep its own email, but may not take one used by another profile. */
    private void checkEmailAvailable(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw emailConflict();
                });
    }

    private OrganizerProfileResponse save(OrganizerProfile profile) {
        try {
            return toResponse(repository.saveAndFlush(profile));
        } catch (DataIntegrityViolationException e) {
            // Two requests can pass the check at the same moment; the unique constraint stops the second
            throw emailConflict();
        }
    }

    private ResponseStatusException emailConflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getOrganizationName(),
                profile.getEmail(),
                profile.getMission(),
                Tags.sorted(profile.getCauses()));
    }
}
