package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import edu.sst.campusequipmentlending.validation.TrimmedLength;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/profiles")
public class LendingDeskProfileController {

	private final LendingDeskProfileService lendingDeskProfileService;

	public LendingDeskProfileController(LendingDeskProfileService lendingDeskProfileService) {
		this.lendingDeskProfileService = lendingDeskProfileService;
	}

	@PostMapping
	public ResponseEntity<LendingDeskProfileResponse> create(
			@Valid @RequestBody LendingDeskProfileCreateRequest request
	) {
		LendingDeskProfileResponse created = lendingDeskProfileService.create(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(created);
	}

	@GetMapping
	public ResponseEntity<LendingDeskProfilePageResponse> findAll(
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "Page index must be at least 0") int page,
			@RequestParam(defaultValue = "10")
			@Min(value = 1, message = "Page size must be at least 1")
			@Max(value = 100, message = "Page size must be at most 100") int size
	) {
		return ResponseEntity.ok(lendingDeskProfileService.findAll(page, size));
	}

	@GetMapping("/{id}")
	public ResponseEntity<LendingDeskProfileResponse> findById(
			@PathVariable @Positive(message = "Profile ID must be a positive number") Long id
	) {
		return ResponseEntity.ok(lendingDeskProfileService.findById(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<LendingDeskProfileResponse> replace(
			@PathVariable @Positive(message = "Profile ID must be a positive number") Long id,
			@Valid @RequestBody LendingDeskProfileReplaceRequest request
	) {
		return ResponseEntity.ok(lendingDeskProfileService.replace(id, request));
	}

	@PatchMapping("/{id}")
	public ResponseEntity<LendingDeskProfileResponse> patch(
			@PathVariable @Positive(message = "Profile ID must be a positive number") Long id,
			@Valid @RequestBody LendingDeskProfilePatchRequest request
	) {
		return ResponseEntity.ok(lendingDeskProfileService.patch(id, request));
	}

	@GetMapping("/search")
	public ResponseEntity<LendingDeskProfilePageResponse> searchByTag(
			@RequestParam
			@NotBlank(message = "Tag must not be blank")
			@TrimmedLength(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
			String tag,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "Page index must be at least 0") int page,
			@RequestParam(defaultValue = "10")
			@Min(value = 1, message = "Page size must be at least 1")
			@Max(value = 100, message = "Page size must be at most 100") int size
	) {
		return ResponseEntity.ok(lendingDeskProfileService.searchByTag(tag, page, size));
	}
}
