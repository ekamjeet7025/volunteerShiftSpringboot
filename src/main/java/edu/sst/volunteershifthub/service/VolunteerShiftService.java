package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class VolunteerShiftService {

    private final VolunteerShiftRepository shiftRepository;
    private final OrganizerProfileRepository profileRepository;

    public VolunteerShiftService(VolunteerShiftRepository shiftRepository,
                                 OrganizerProfileRepository profileRepository) {
        this.shiftRepository = shiftRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        VolunteerShift shift = new VolunteerShift();
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title().trim());
        shift.setDescription(request.description().trim());
        shift.setTags(Tags.clean(request.tags()));
        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> findAll() {
        return shiftRepository.findAll(Sort.by("id")).stream().map(this::toResponse).toList();
    }

    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getShift(id));
    }

    @Transactional
    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift shift = getShift(id);
        shift.setOwner(getOwner(request.ownerId()));
        shift.setTitle(request.title().trim());
        shift.setDescription(request.description().trim());
        shift.setTags(Tags.clean(request.tags()));
        return toResponse(shiftRepository.save(shift));
    }

    @Transactional
    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift shift = getShift(id);
        if (request.ownerId() != null) {
            shift.setOwner(getOwner(request.ownerId()));
        }
        if (request.title() != null) {
            shift.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            shift.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            shift.setTags(Tags.clean(request.tags()));
        }
        return toResponse(shiftRepository.save(shift));
    }

    public List<VolunteerShiftResponse> searchByTag(String tag) {
        return shiftRepository.findDistinctByTag(Tags.searchTerm(tag)).stream().map(this::toResponse).toList();
    }

    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        // Unknown owner is a 404; a known owner with no shifts is an empty list
        getOwner(ownerId);
        return shiftRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private VolunteerShift getShift(Long id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing " + id + " not found"));
    }

    private OrganizerProfile getOwner(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Owner profile " + ownerId + " not found"));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                Tags.sorted(shift.getTags()),
                shift.getOwner().getId());
    }
}
