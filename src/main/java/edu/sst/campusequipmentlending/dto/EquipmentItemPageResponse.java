package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record EquipmentItemPageResponse(
		List<EquipmentItemResponse> content,
		Integer page,
		Integer size,
		Long totalElements,
		Integer totalPages,
		Boolean first,
		Boolean last
) {
}
