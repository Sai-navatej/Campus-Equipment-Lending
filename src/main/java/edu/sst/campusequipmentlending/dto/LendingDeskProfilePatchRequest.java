package edu.sst.campusequipmentlending.dto;

import java.util.List;

public class LendingDeskProfilePatchRequest {

	private String deskName;
	private boolean deskNameSet;

	private String email;
	private boolean emailSet;

	private String equipmentSummary;
	private boolean equipmentSummarySet;

	private List<String> tags;
	private boolean tagsSet;

	public String getDeskName() {
		return deskName;
	}

	public void setDeskName(String deskName) {
		this.deskName = deskName;
		this.deskNameSet = true;
	}

	public boolean isDeskNameSet() {
		return deskNameSet;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
		this.emailSet = true;
	}

	public boolean isEmailSet() {
		return emailSet;
	}

	public String getEquipmentSummary() {
		return equipmentSummary;
	}

	public void setEquipmentSummary(String equipmentSummary) {
		this.equipmentSummary = equipmentSummary;
		this.equipmentSummarySet = true;
	}

	public boolean isEquipmentSummarySet() {
		return equipmentSummarySet;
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
}
