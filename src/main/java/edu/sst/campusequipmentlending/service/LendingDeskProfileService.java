package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LendingDeskProfileService {

	private final LendingDeskProfileRepository lendingDeskProfileRepository;

	public LendingDeskProfileService(LendingDeskProfileRepository lendingDeskProfileRepository) {
		this.lendingDeskProfileRepository = lendingDeskProfileRepository;
	}

	@Transactional
	public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
		if (request == null) {
			throw new InvalidRequestException("Request body is required");
		}
		LendingDeskProfile profile = new LendingDeskProfile();
		applyFullState(
				profile,
				request.getDeskName(),
				request.getEmail(),
				request.getEquipmentSummary(),
				request.getTags(),
				null
		);
		return toResponse(saveAndFlushHandlingEmailConflict(profile));
	}

	@Transactional(readOnly = true)
	public LendingDeskProfilePageResponse findAll(int page, int size) {
		Pageable pageable = ValidationSupport.createPageable(page, size);
		return toPageResponse(lendingDeskProfileRepository.findAll(pageable));
	}

	@Transactional(readOnly = true)
	public LendingDeskProfileResponse findById(Long id) {
		Long validId = ValidationSupport.requirePositiveId(id, "Profile ID");
		return toResponse(getProfileOrThrow(validId));
	}

	@Transactional
	public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
		Long validId = ValidationSupport.requirePositiveId(id, "Profile ID");
		if (request == null) {
			throw new InvalidRequestException("Request body is required");
		}
		LendingDeskProfile profile = getProfileOrThrow(validId);
		applyFullState(
				profile,
				request.getDeskName(),
				request.getEmail(),
				request.getEquipmentSummary(),
				request.getTags(),
				profile.getId()
		);
		return toResponse(saveAndFlushHandlingEmailConflict(profile));
	}

	@Transactional
	public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
		Long validId = ValidationSupport.requirePositiveId(id, "Profile ID");
		if (request == null) {
			throw new InvalidRequestException("Patch request body is required");
		}
		LendingDeskProfile profile = getProfileOrThrow(validId);

		if (request.isDeskNameSet()) {
			profile.setDeskName(ValidationSupport.requireTrimmedLength(request.getDeskName(), "Desk name", 2, 100));
		}
		if (request.isEmailSet()) {
			String validEmail = ValidationSupport.requireValidEmail(request.getEmail());
			ensureEmailAvailable(validEmail, profile.getId());
			profile.setEmail(validEmail);
		}
		if (request.isEquipmentSummarySet()) {
			profile.setEquipmentSummary(
					ValidationSupport.requireTrimmedLength(request.getEquipmentSummary(), "Equipment summary", 5, 1000)
			);
		}
		if (request.isTagsSet()) {
			profile.setTags(ValidationSupport.normalizeTags(request.getTags()));
		}

		return toResponse(saveAndFlushHandlingEmailConflict(profile));
	}

	@Transactional(readOnly = true)
	public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
		String normalizedTag = ValidationSupport.requireSearchTag(tag);
		Pageable pageable = ValidationSupport.createPageable(page, size);
		return toPageResponse(lendingDeskProfileRepository.findDistinctByTag(normalizedTag, pageable));
	}

	private void applyFullState(
			LendingDeskProfile profile,
			String deskName,
			String email,
			String equipmentSummary,
			List<String> tags,
			Long currentProfileId
	) {
		String validDeskName = ValidationSupport.requireTrimmedLength(deskName, "Desk name", 2, 100);
		String validEmail = ValidationSupport.requireValidEmail(email);
		String validSummary = ValidationSupport.requireTrimmedLength(equipmentSummary, "Equipment summary", 5, 1000);
		ensureEmailAvailable(validEmail, currentProfileId);

		profile.setDeskName(validDeskName);
		profile.setEmail(validEmail);
		profile.setEquipmentSummary(validSummary);
		profile.setTags(ValidationSupport.normalizeTags(tags));
	}

	private void ensureEmailAvailable(String email, Long currentProfileId) {
		lendingDeskProfileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
			if (currentProfileId == null || !existing.getId().equals(currentProfileId)) {
				throw new DuplicateLendingDeskProfileEmailException(email);
			}
		});
	}

	private LendingDeskProfile saveAndFlushHandlingEmailConflict(LendingDeskProfile profile) {
		try {
			return lendingDeskProfileRepository.saveAndFlush(profile);
		} catch (DataIntegrityViolationException ex) {
			throw new DuplicateLendingDeskProfileEmailException(profile.getEmail());
		}
	}

	private LendingDeskProfile getProfileOrThrow(Long id) {
		return lendingDeskProfileRepository.findById(id)
				.orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
	}

	private LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> pageData) {
		List<LendingDeskProfileResponse> content = pageData.getContent().stream()
				.map(this::toResponse)
				.toList();
		boolean empty = pageData.getTotalElements() == 0;
		return new LendingDeskProfilePageResponse(
				content,
				pageData.getNumber(),
				pageData.getSize(),
				pageData.getTotalElements(),
				pageData.getTotalPages(),
				empty || pageData.isFirst(),
				empty || pageData.isLast()
		);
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
