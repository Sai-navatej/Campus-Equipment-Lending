package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class LendingDeskProfileReplaceRequest {

	@NotBlank(message = "Desk name is required")
	@Size(max = 150, message = "Desk name must be at most 150 characters")
	private String deskName;

	@NotBlank(message = "Contact email is required")
	@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Contact email must be a valid email address")
	@Size(max = 255, message = "Contact email must be at most 255 characters")
	private String email;

	@NotBlank(message = "Equipment summary is required")
	@Size(max = 2000, message = "Equipment summary must be at most 2000 characters")
	private String equipmentSummary;

	private List<String> tags;

	public String getDeskName() {
		return deskName;
	}

	public void setDeskName(String deskName) {
		this.deskName = deskName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getEquipmentSummary() {
		return equipmentSummary;
	}

	public void setEquipmentSummary(String equipmentSummary) {
		this.equipmentSummary = equipmentSummary;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags;
	}
}
