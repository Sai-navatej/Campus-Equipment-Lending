package edu.sst.campusequipmentlending;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Transactional
class CampusEquipmentLendingApiTests {

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private LendingDeskProfileRepository profileRepository;

	@Autowired
	private EquipmentItemRepository itemRepository;

	@MockitoSpyBean
	private LendingDeskProfileService lendingDeskProfileService;

	private MockMvc mockMvc;

	@BeforeEach
	void setup() {
		this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
	}

	@Test
	void sampleWalkthroughAndPaginatedTagAndOwnerLookups() throws Exception {
		// 1. Create Media Lab Lending Desk
		String profileJson = """
				{
				  "deskName": "Media Lab Lending Desk",
				  "email": "media-desk@example.test",
				  "equipmentSummary": "Camera and audio equipment",
				  "tags": ["media"]
				}
				""";

		MvcResult profileResult = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(profileJson))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.deskName", is("Media Lab Lending Desk")))
				.andExpect(jsonPath("$.email", is("media-desk@example.test")))
				.andExpect(jsonPath("$.equipmentSummary", is("Camera and audio equipment")))
				.andExpect(jsonPath("$.tags", hasSize(1)))
				.andExpect(jsonPath("$.tags[0]", is("media")))
				.andReturn();

		long profileId = readId(profileResult);

		// 2. Create Camera CAM-014 under that profile
		String itemJson = """
				{
				  "assetName": "Camera CAM-014",
				  "description": "Mirrorless camera kit with battery and bag",
				  "tags": ["camera"],
				  "ownerId": %d
				}
				""".formatted(profileId);

		MvcResult itemResult = mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content(itemJson))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.assetName", is("Camera CAM-014")))
				.andExpect(jsonPath("$.description", is("Mirrorless camera kit with battery and bag")))
				.andExpect(jsonPath("$.tags[0]", is("camera")))
				.andExpect(jsonPath("$.ownerId", is((int) profileId)))
				.andExpect(jsonPath("$.ownerDeskName", is("Media Lab Lending Desk")))
				.andReturn();

		long itemId = readId(itemResult);

		// 3. Find each record by tag (exact & mixed case, partial must not match)
		mockMvc.perform(get("/api/profiles/search").param("tag", "MeDiA"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id", is((int) profileId)))
				.andExpect(jsonPath("$.page", is(0)))
				.andExpect(jsonPath("$.size", is(10)))
				.andExpect(jsonPath("$.totalElements", is(1)))
				.andExpect(jsonPath("$.totalPages", is(1)))
				.andExpect(jsonPath("$.first", is(true)))
				.andExpect(jsonPath("$.last", is(true)));

		mockMvc.perform(get("/api/profiles/search").param("tag", "med"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements", is(0)))
				.andExpect(jsonPath("$.totalPages", is(0)))
				.andExpect(jsonPath("$.first", is(true)))
				.andExpect(jsonPath("$.last", is(true)));

		mockMvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id", is((int) itemId)))
				.andExpect(jsonPath("$.totalElements", is(1)))
				.andExpect(jsonPath("$.totalPages", is(1)));

		mockMvc.perform(get("/api/listings/search").param("tag", "cam"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements", is(0)))
				.andExpect(jsonPath("$.totalPages", is(0)))
				.andExpect(jsonPath("$.first", is(true)))
				.andExpect(jsonPath("$.last", is(true)));

		// 4. Retrieve listing through its owner (paginated)
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id", is((int) itemId)))
				.andExpect(jsonPath("$.content[0].assetName", is("Camera CAM-014")))
				.andExpect(jsonPath("$.totalElements", is(1)))
				.andExpect(jsonPath("$.totalPages", is(1)))
				.andExpect(jsonPath("$.first", is(true)))
				.andExpect(jsonPath("$.last", is(true)));
	}

	@Test
	void profileCrudPutVsPatchValidationAndConflictHandling() throws Exception {
		long id1 = createProfile("Robotics Desk", "robotics@example.test", "Robots and sensors", "[\"robotics\", \"sensors\"]");
		createProfile("Audio Desk", "audio@example.test", "Microphones and mixers", "[\"audio\"]");

		// GET all (paginated) and GET by ID
		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.totalElements", is(2)))
				.andExpect(jsonPath("$.totalPages", is(1)))
				.andExpect(jsonPath("$.first", is(true)))
				.andExpect(jsonPath("$.last", is(true)));

		mockMvc.perform(get("/api/profiles/{id}", id1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.deskName", is("Robotics Desk")));

		// Duplicate email (case-insensitive) -> 409 Conflict with ErrorResponse
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": "Another Desk",
								  "email": "ROBOTICS@example.test",
								  "equipmentSummary": "Duplicate email check",
								  "tags": ["robotics"]
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status", is(409)))
				.andExpect(jsonPath("$.path", is("/api/profiles")))
				.andExpect(jsonPath("$.errors").isMap());

		// PUT replaces full editable state, preserves ID, allows keeping same email
		mockMvc.perform(put("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": "Robotics & Mechatronics Desk",
								  "email": "robotics@example.test",
								  "equipmentSummary": "Full robotics kits and actuators",
								  "tags": ["mechatronics"]
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id", is((int) id1)))
				.andExpect(jsonPath("$.deskName", is("Robotics & Mechatronics Desk")))
				.andExpect(jsonPath("$.equipmentSummary", is("Full robotics kits and actuators")))
				.andExpect(jsonPath("$.tags", hasSize(1)))
				.andExpect(jsonPath("$.tags[0]", is("mechatronics")));

		// Empty PATCH {} is a valid no-op
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.deskName", is("Robotics & Mechatronics Desk")))
				.andExpect(jsonPath("$.tags[0]", is("mechatronics")));

		// PATCH updates only supplied field and preserves the rest
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "equipmentSummary": "Updated summary only"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id", is((int) id1)))
				.andExpect(jsonPath("$.deskName", is("Robotics & Mechatronics Desk")))
				.andExpect(jsonPath("$.email", is("robotics@example.test")))
				.andExpect(jsonPath("$.equipmentSummary", is("Updated summary only")))
				.andExpect(jsonPath("$.tags[0]", is("mechatronics")));

		// PATCH with [] clears tags
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tags": []
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andExpect(jsonPath("$.deskName", is("Robotics & Mechatronics Desk")));

		// PATCH explicit null on tags or required fields -> 400 Bad Request with field details, state unchanged
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tags": null
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.tags").isString());

		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": null
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.deskName").isString());

		// PATCH invalid field value -> 400 Bad Request and previous state remains intact
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": " A "
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.deskName").isString());

		mockMvc.perform(get("/api/profiles/{id}", id1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.deskName", is("Robotics & Mechatronics Desk")));

		// PATCH conflicting email belonging to another profile -> 409 Conflict
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "AUDIO@example.test"
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status", is(409)));

		// Invalid POST input -> 400 Bad Request with field error map
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": " X ",
								  "email": "not-an-email",
								  "equipmentSummary": "abcd",
								  "tags": null
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.deskName").isString())
				.andExpect(jsonPath("$.errors.email").isString())
				.andExpect(jsonPath("$.errors.equipmentSummary").isString())
				.andExpect(jsonPath("$.errors.tags").isString());

		// Missing profile -> 404 Not Found
		mockMvc.perform(get("/api/profiles/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status", is(404)))
				.andExpect(jsonPath("$.path", is("/api/profiles/999999")));
	}

	@Test
	void equipmentItemCrudPutVsPatchValidationAndOwnerChecks() throws Exception {
		long deskA = createProfile("Desk A", "deska@example.test", "AV gear and stands", "[\"av\"]");
		long deskB = createProfile("Desk B", "deskb@example.test", "Lab gear and scopes", "[\"lab\"]");

		// Existing owner with 0 listings returns 200 OK empty page
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", deskA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.totalElements", is(0)))
				.andExpect(jsonPath("$.totalPages", is(0)))
				.andExpect(jsonPath("$.first", is(true)))
				.andExpect(jsonPath("$.last", is(true)));

		// Unknown owner on by-owner -> 404 Not Found
		mockMvc.perform(get("/api/listings/by-owner/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status", is(404)));

		// Create listing under unknown owner -> 404 Not Found
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "assetName": "Orphan Unit",
								  "description": "No desk assigned here",
								  "tags": ["misc"],
								  "ownerId": 999999
								}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status", is(404)));

		// Create valid listing
		long itemId = createItem("Zoom H6 Recorder", "Portable 6-track audio recorder", "[\"audio\", \"recorder\"]", deskA);

		// GET all (paginated) & by ID
		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.totalElements", is(1)));

		mockMvc.perform(get("/api/listings/{id}", itemId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.assetName", is("Zoom H6 Recorder")))
				.andExpect(jsonPath("$.ownerId", is((int) deskA)));

		// PUT replaces full editable state including ownerId and tags
		mockMvc.perform(put("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "assetName": "Zoom H6 Kit",
								  "description": "Recorder with XY mic and SD card",
								  "tags": ["field-audio"],
								  "ownerId": %d
								}
								""".formatted(deskB)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id", is((int) itemId)))
				.andExpect(jsonPath("$.assetName", is("Zoom H6 Kit")))
				.andExpect(jsonPath("$.tags", containsInAnyOrder("field-audio")))
				.andExpect(jsonPath("$.ownerId", is((int) deskB)))
				.andExpect(jsonPath("$.ownerDeskName", is("Desk B")));

		// PATCH one field preserves all others
		mockMvc.perform(patch("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "assetName": "Zoom H6 Kit Pro"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.assetName", is("Zoom H6 Kit Pro")))
				.andExpect(jsonPath("$.description", is("Recorder with XY mic and SD card")))
				.andExpect(jsonPath("$.tags", hasItem("field-audio")))
				.andExpect(jsonPath("$.ownerId", is((int) deskB)));

		// PATCH explicit null on ownerId -> 400 Bad Request
		mockMvc.perform(patch("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "ownerId": null
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.ownerId").isString());

		// PATCH unknown ownerId -> 404 Not Found
		mockMvc.perform(patch("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "ownerId": 999999
								}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status", is(404)));

		// PATCH empty [] clears tags
		mockMvc.perform(patch("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tags": []
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)));

		// PATCH > 10 tags -> 400 Bad Request
		mockMvc.perform(patch("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tags": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"]
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.tags").isString());

		// Missing listing -> 404 Not Found
		mockMvc.perform(get("/api/listings/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status", is(404)));
	}

	@Test
	void paginationAcrossAllFiveRoutesAndOutOfRangePages() throws Exception {
		long p1 = createProfile("Desk 01", "d1@example.test", "Equipment summary one", "[\"camera\", \"media\"]");
		long p2 = createProfile("Desk 02", "d2@example.test", "Equipment summary two", "[\"camera\"]");
		long p3 = createProfile("Desk 03", "d3@example.test", "Equipment summary three", "[\"camera\"]");

		long i1 = createItem("Cam A", "Description for Cam A", "[\"camera\", \"lens\"]", p1);
		long i2 = createItem("Cam B", "Description for Cam B", "[\"camera\"]", p1);
		long i3 = createItem("Cam C", "Description for Cam C", "[\"camera\"]", p1);

		// /api/profiles page 0 size 2 & page 1 size 2
		mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id", is((int) p1)))
				.andExpect(jsonPath("$.content[1].id", is((int) p2)))
				.andExpect(jsonPath("$.page", is(0)))
				.andExpect(jsonPath("$.size", is(2)))
				.andExpect(jsonPath("$.totalElements", is(3)))
				.andExpect(jsonPath("$.totalPages", is(2)))
				.andExpect(jsonPath("$.first", is(true)))
				.andExpect(jsonPath("$.last", is(false)));

		mockMvc.perform(get("/api/profiles").param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id", is((int) p3)))
				.andExpect(jsonPath("$.first", is(false)))
				.andExpect(jsonPath("$.last", is(true)));

		// Out-of-range page returns 200 with empty content and accurate totals
		mockMvc.perform(get("/api/profiles/search").param("tag", "camera").param("page", "5").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.page", is(5)))
				.andExpect(jsonPath("$.size", is(2)))
				.andExpect(jsonPath("$.totalElements", is(3)))
				.andExpect(jsonPath("$.totalPages", is(2)))
				.andExpect(jsonPath("$.first", is(false)))
				.andExpect(jsonPath("$.last", is(true)));

		// /api/listings, /api/listings/search, /api/listings/by-owner/{ownerId}
		mockMvc.perform(get("/api/listings").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(2)))
				.andExpect(jsonPath("$.content[0].id", is((int) i1)))
				.andExpect(jsonPath("$.content[1].id", is((int) i2)))
				.andExpect(jsonPath("$.totalElements", is(3)))
				.andExpect(jsonPath("$.totalPages", is(2)));

		mockMvc.perform(get("/api/listings/search").param("tag", "CAMERA").param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id", is((int) i3)))
				.andExpect(jsonPath("$.totalElements", is(3)))
				.andExpect(jsonPath("$.totalPages", is(2)));

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", p1).param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id", is((int) i3)))
				.andExpect(jsonPath("$.totalElements", is(3)))
				.andExpect(jsonPath("$.totalPages", is(2)));
	}

	@Test
	void pathQueryMalformedFrameworkAndCatchAllErrorResponses() throws Exception {
		// Invalid path variable & type mismatch
		mockMvc.perform(get("/api/profiles/0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.id").isString());

		mockMvc.perform(get("/api/listings/by-owner/-3"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.ownerId").isString());

		mockMvc.perform(get("/api/profiles/not-a-number"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.id").isString());

		// Invalid paging and search params
		mockMvc.perform(get("/api/profiles").param("page", "-1").param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.page").isString())
				.andExpect(jsonPath("$.errors.size").isString());

		mockMvc.perform(get("/api/profiles/search"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.tag").isString());

		mockMvc.perform(get("/api/listings/search").param("tag", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.tag").isString());

		mockMvc.perform(get("/api/listings/search").param("tag", "a".repeat(41)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors.tag").isString());

		// Malformed JSON
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{bad-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status", is(400)))
				.andExpect(jsonPath("$.errors").isMap());

		// Framework HTTP errors preserved (405, 415)
		mockMvc.perform(delete("/api/profiles/1"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status", is(405)));

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.TEXT_PLAIN)
						.content("plain text"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status", is(415)));

		// Simulated unexpected exception exercises catchAll -> safe 500 response
		doThrow(new RuntimeException("Simulated database driver failure"))
				.when(lendingDeskProfileService).findAll(anyInt(), anyInt());

		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status", is(500)))
				.andExpect(jsonPath("$.message", is("Internal server error")))
				.andExpect(jsonPath("$.path", is("/api/profiles")))
				.andExpect(jsonPath("$.errors").isEmpty());
	}

	@Test
	void repositoryDistinctPagedQueriesReturnEachRecordOnce() throws Exception {
		long profileId = createProfile("Multi-tag Desk", "multi@example.test", "Mixed items and gear", "[\"Media\", \"audio\"]");
		createItem("Tripod", "Carbon tripod kit", "[\"camera\", \"support\"]", profileId);

		var pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id"));
		var profiles = profileRepository.findDistinctByTag("media", pageable);
		var items = itemRepository.findDistinctByTag("CAMERA", pageable);
		var byOwner = itemRepository.findByOwner_Id(profileId, pageable);
		var byEmail = profileRepository.findByEmailIgnoreCase("MULTI@EXAMPLE.TEST");

		Assertions.assertEquals(1, profiles.getTotalElements());
		Assertions.assertEquals(1, items.getTotalElements());
		Assertions.assertEquals(1, byOwner.getTotalElements());
		Assertions.assertTrue(byEmail.isPresent());
	}

	private long createProfile(String deskName, String email, String summary, String tagsJsonArray) throws Exception {
		String payload = """
				{
				  "deskName": "%s",
				  "email": "%s",
				  "equipmentSummary": "%s",
				  "tags": %s
				}
				""".formatted(deskName, email, summary, tagsJsonArray);

		MvcResult result = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private long createItem(String assetName, String description, String tagsJsonArray, long ownerId) throws Exception {
		String payload = """
				{
				  "assetName": "%s",
				  "description": "%s",
				  "tags": %s,
				  "ownerId": %d
				}
				""".formatted(assetName, description, tagsJsonArray, ownerId);

		MvcResult result = mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private long readId(MvcResult result) throws Exception {
		JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
		return node.get("id").asLong();
	}
}
