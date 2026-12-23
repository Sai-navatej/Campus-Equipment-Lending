package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record LendingDeskProfilePageResponse(
		List<LendingDeskProfileResponse> content,
		Integer page,
		Integer size,
		Long totalElements,
		Integer totalPages,
		Boolean first,
		Boolean last
) {
}
