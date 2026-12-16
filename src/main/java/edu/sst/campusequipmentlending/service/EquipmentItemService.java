package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EquipmentItemService {

	private final EquipmentItemRepository equipmentItemRepository;
	private final LendingDeskProfileRepository lendingDeskProfileRepository;

	public EquipmentItemService(
			EquipmentItemRepository equipmentItemRepository,
			LendingDeskProfileRepository lendingDeskProfileRepository
	) {
		this.equipmentItemRepository = equipmentItemRepository;
		this.lendingDeskProfileRepository = lendingDeskProfileRepository;
	}

	@Transactional
	public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
		EquipmentItem item = new EquipmentItem();
		applyFullState(
				item,
				request.getAssetName(),
				request.getDescription(),
				request.getTags(),
				request.getOwnerId()
		);
		return toResponse(equipmentItemRepository.save(item));
	}

	@Transactional(readOnly = true)
	public List<EquipmentItemResponse> findAll() {
		return equipmentItemRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public EquipmentItemResponse findById(Long id) {
		return toResponse(getItemOrThrow(id));
	}

	@Transactional
	public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
		EquipmentItem item = getItemOrThrow(id);
		applyFullState(
				item,
				request.getAssetName(),
				request.getDescription(),
				request.getTags(),
				request.getOwnerId()
		);
		return toResponse(equipmentItemRepository.save(item));
	}

	@Transactional
	public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patch request body is required");
		}
		EquipmentItem item = getItemOrThrow(id);

		if (request.isAssetNameSet()) {
			item.setAssetName(ValidationSupport.requireNonBlank(request.getAssetName(), "Asset name", 150));
		}
		if (request.isDescriptionSet()) {
			item.setDescription(ValidationSupport.requireNonBlank(request.getDescription(), "Description", 2000));
		}
		if (request.isTagsSet()) {
			item.setTags(ValidationSupport.normalizeTags(request.getTags()));
		}
		if (request.isOwnerIdSet()) {
			item.setOwner(findOwnerOrThrow(request.getOwnerId()));
		}

		return toResponse(equipmentItemRepository.save(item));
	}

	@Transactional(readOnly = true)
	public List<EquipmentItemResponse> searchByTag(String tag) {
		String normalizedTag = ValidationSupport.requireSearchTag(tag);
		return equipmentItemRepository.findDistinctByTag(normalizedTag).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
		Long validOwnerId = ValidationSupport.requirePositiveId(ownerId, "Owner ID");
		if (!lendingDeskProfileRepository.existsById(validOwnerId)) {
			throw new ResponseStatusException(
					HttpStatus.NOT_FOUND,
					"Lending desk profile not found with id: " + validOwnerId
			);
		}
		return equipmentItemRepository.findByOwner_Id(validOwnerId).stream()
				.map(this::toResponse)
				.toList();
	}

	private void applyFullState(
			EquipmentItem item,
			String assetName,
			String description,
			List<String> tags,
			Long ownerId
	) {
		String validAssetName = ValidationSupport.requireNonBlank(assetName, "Asset name", 150);
		String validDescription = ValidationSupport.requireNonBlank(description, "Description", 2000);
		LendingDeskProfile owner = findOwnerOrThrow(ownerId);

		item.setAssetName(validAssetName);
		item.setDescription(validDescription);
		item.setTags(ValidationSupport.normalizeTags(tags));
		item.setOwner(owner);
	}

	private LendingDeskProfile findOwnerOrThrow(Long ownerId) {
		Long validOwnerId = ValidationSupport.requirePositiveId(ownerId, "Owner ID");
		return lendingDeskProfileRepository.findById(validOwnerId)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Owning lending desk profile not found with id: " + validOwnerId
				));
	}

	private EquipmentItem getItemOrThrow(Long id) {
		return equipmentItemRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND,
						"Equipment item not found with id: " + id
				));
	}

	private EquipmentItemResponse toResponse(EquipmentItem item) {
		LendingDeskProfile owner = item.getOwner();
		return new EquipmentItemResponse(
				item.getId(),
				item.getAssetName(),
				item.getDescription(),
				List.copyOf(item.getTags()),
				owner.getId(),
				owner.getDeskName()
		);
	}
}
