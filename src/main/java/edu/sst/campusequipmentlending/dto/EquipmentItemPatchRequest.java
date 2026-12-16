package edu.sst.campusequipmentlending.dto;

import java.util.List;

public class EquipmentItemPatchRequest {

	private String assetName;
	private boolean assetNameSet;

	private String description;
	private boolean descriptionSet;

	private List<String> tags;
	private boolean tagsSet;

	private Long ownerId;
	private boolean ownerIdSet;

	public String getAssetName() {
		return assetName;
	}

	public void setAssetName(String assetName) {
		this.assetName = assetName;
		this.assetNameSet = true;
	}

	public boolean isAssetNameSet() {
		return assetNameSet;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
		this.descriptionSet = true;
	}

	public boolean isDescriptionSet() {
		return descriptionSet;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags;
		this.tagsSet = true;
	}

	public boolean isTagsSet() {
		return tagsSet;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
		this.ownerIdSet = true;
	}

	public boolean isOwnerIdSet() {
		return ownerIdSet;
	}
}
