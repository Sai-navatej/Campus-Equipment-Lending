package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LendingDeskProfileService {

	private final LendingDeskProfileRepository lendingDeskProfileRepository;

	public LendingDeskProfileService(LendingDeskProfileRepository lendingDeskProfileRepository) {
		this.lendingDeskProfileRepository = lendingDeskProfileRepository;
	}

	@Transactional
	public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
		LendingDeskProfile profile = new LendingDeskProfile();
		applyFullState(
				profile,
				request.getDeskName(),
				request.getEmail(),
				request.getEquipmentSummary(),
				request.getTags(),
				null
		);
		return toResponse(lendingDeskProfileRepository.save(profile));
	}

	@Transactional(readOnly = true)
	public List<LendingDeskProfileResponse> findAll() {
		return lendingDeskProfileRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public LendingDeskProfileResponse findById(Long id) {
		return toResponse(getProfileOrThrow(id));
	}

	@Transactional
	public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
		LendingDeskProfile profile = getProfileOrThrow(id);
		applyFullState(
				profile,
				request.getDeskName(),
				request.getEmail(),
				request.getEquipmentSummary(),
				request.getTags(),
				profile.getId()
		);
		return toResponse(lendingDeskProfileRepository.save(profile));
	}

	@Transactional
	public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patch request body is required");
		}
		LendingDeskProfile profile = getProfileOrThrow(id);

		if (request.isDeskNameSet()) {
			profile.setDeskName(ValidationSupport.requireNonBlank(request.getDeskName(), "Desk name", 150));
		}
		if (request.isEmailSet()) {
			String validEmail = ValidationSupport.requireValidEmail(request.getEmail());
			ensureEmailAvailable(validEmail, profile.getId());
			profile.setEmail(validEmail);
		}
		if (request.isEquipmentSummarySet()) {
			profile.setEquipmentSummary(
					ValidationSupport.requireNonBlank(request.getEquipmentSummary(), "Equipment summary", 2000)
			);
		}
		if (request.isTagsSet()) {
			profile.setTags(ValidationSupport.normalizeTags(request.getTags()));
		}

		return toResponse(lendingDeskProfileRepository.save(profile));
	}

	@Transactional(readOnly = true)
	public List<LendingDeskProfileResponse> searchByTag(String tag) {
		String normalizedTag = ValidationSupport.requireSearchTag(tag);
		return lendingDeskProfileRepository.findDistinctByTag(normalizedTag).stream()
				.map(this::toResponse)
				.toList();
	}

	private void applyFullState(
			LendingDeskProfile profile,
			String deskName,
			String email,
			String equipmentSummary,
			List<String> tags,
			Long currentProfileId
	) {
		String validDeskName = ValidationSupport.requireNonBlank(deskName, "Desk name", 150);
		String validEmail = ValidationSupport.requireValidEmail(email);
		String validSummary = ValidationSupport.requireNonBlank(equipmentSummary, "Equipment summary", 2000);
		ensureEmailAvailable(validEmail, currentProfileId);

		profile.setDeskName(validDeskName);
		profile.setEmail(validEmail);
		profile.setEquipmentSummary(validSummary);
		profile.setTags(ValidationSupport.normalizeTags(tags));
	}

	private void ensureEmailAvailable(String email, Long currentProfileId) {
		lendingDeskProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
			if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
				throw new ResponseStatusException(
						HttpStatus.CONFLICT,
						"A lending desk profile with contact email '" + email + "' already exists"
				);
			}
		});
	}

	private LendingDeskProfile getProfileOrThrow(Long id) {
		return lendingDeskProfileRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Lending desk profile not found with id: " + id
				));
	}

	private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
		return new LendingDeskProfileResponse(
				profile.getId(),
				profile.getDeskName(),
				profile.getEmail(),
				profile.getEquipmentSummary(),
				List.copyOf(profile.getTags())
		);
	}
}
