package edu.sst.campusequipmentlending.validation;

import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidEquipmentItemPatchValidator
		implements ConstraintValidator<ValidEquipmentItemPatch, EquipmentItemPatchRequest> {

	@Override
	public boolean isValid(EquipmentItemPatchRequest request, ConstraintValidatorContext context) {
		if (request == null) {
			return true;
		}
		context.disableDefaultConstraintViolation();
		boolean valid = true;
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isAssetNameSet(), request.getAssetName(), "assetName", "Asset name must not be null", context);
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isDescriptionSet(),
				request.getDescription(),
				"description",
				"Description must not be null",
				context
		);
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isTagsSet(), request.getTags(), "tags", "Tags array must not be null", context);
		valid &= PatchValidationSupport.rejectExplicitNull(
				request.isOwnerIdSet(), request.getOwnerId(), "ownerId", "Owner ID must not be null", context);
		return valid;
	}
}
