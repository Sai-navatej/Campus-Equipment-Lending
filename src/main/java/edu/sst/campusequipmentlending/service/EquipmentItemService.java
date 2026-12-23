package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
		if (request == null) {
			throw new InvalidRequestException("Request body is required");
		}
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
	public EquipmentItemPageResponse findAll(int page, int size) {
		Pageable pageable = ValidationSupport.createPageable(page, size);
		return toPageResponse(equipmentItemRepository.findAll(pageable));
	}

	@Transactional(readOnly = true)
	public EquipmentItemResponse findById(Long id) {
		Long validId = ValidationSupport.requirePositiveId(id, "Listing ID");
		return toResponse(getItemOrThrow(validId));
	}

	@Transactional
	public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
		Long validId = ValidationSupport.requirePositiveId(id, "Listing ID");
		if (request == null) {
			throw new InvalidRequestException("Request body is required");
		}
		EquipmentItem item = getItemOrThrow(validId);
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
		Long validId = ValidationSupport.requirePositiveId(id, "Listing ID");
		if (request == null) {
			throw new InvalidRequestException("Patch request body is required");
		}
		EquipmentItem item = getItemOrThrow(validId);

		if (request.isAssetNameSet()) {
			item.setAssetName(ValidationSupport.requireTrimmedLength(request.getAssetName(), "Asset name", 2, 100));
		}
		if (request.isDescriptionSet()) {
			item.setDescription(ValidationSupport.requireTrimmedLength(request.getDescription(), "Description", 5, 1000));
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
	public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
		String normalizedTag = ValidationSupport.requireSearchTag(tag);
		Pageable pageable = ValidationSupport.createPageable(page, size);
		return toPageResponse(equipmentItemRepository.findDistinctByTag(normalizedTag, pageable));
	}

	@Transactional(readOnly = true)
	public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
		Long validOwnerId = ValidationSupport.requirePositiveId(ownerId, "Owner ID");
		Pageable pageable = ValidationSupport.createPageable(page, size);
		if (!lendingDeskProfileRepository.existsById(validOwnerId)) {
			throw new LendingDeskProfileNotFoundException(validOwnerId);
		}
		return toPageResponse(equipmentItemRepository.findByOwner_Id(validOwnerId, pageable));
	}

	private void applyFullState(
			EquipmentItem item,
			String assetName,
			String description,
			List<String> tags,
			Long ownerId
	) {
		String validAssetName = ValidationSupport.requireTrimmedLength(assetName, "Asset name", 2, 100);
		String validDescription = ValidationSupport.requireTrimmedLength(description, "Description", 5, 1000);
		LendingDeskProfile owner = findOwnerOrThrow(ownerId);

		item.setAssetName(validAssetName);
		item.setDescription(validDescription);
		item.setTags(ValidationSupport.normalizeTags(tags));
		item.setOwner(owner);
	}

	private LendingDeskProfile findOwnerOrThrow(Long ownerId) {
		Long validOwnerId = ValidationSupport.requirePositiveId(ownerId, "Owner ID");
		return lendingDeskProfileRepository.findById(validOwnerId)
				.orElseThrow(() -> new LendingDeskProfileNotFoundException(validOwnerId));
	}

	private EquipmentItem getItemOrThrow(Long id) {
		return equipmentItemRepository.findById(id)
				.orElseThrow(() -> new EquipmentItemNotFoundException(id));
	}

	private EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> pageData) {
		List<EquipmentItemResponse> content = pageData.getContent().stream()
				.map(this::toResponse)
				.toList();
		boolean empty = pageData.getTotalElements() == 0;
		return new EquipmentItemPageResponse(
				content,
				pageData.getNumber(),
				pageData.getSize(),
				pageData.getTotalElements(),
				pageData.getTotalPages(),
				empty || pageData.isFirst(),
				empty || pageData.isLast()
		);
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
