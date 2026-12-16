package edu.sst.campusequipmentlending;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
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

	private MockMvc mockMvc;

	@BeforeEach
	void setup() {
		this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
	}

	@Test
	void sampleWalkthroughAndTagAndOwnerLookups() throws Exception {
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
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) profileId)));

		mockMvc.perform(get("/api/profiles/search").param("tag", "med"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		mockMvc.perform(get("/api/listings/search").param("tag", "CAMERA"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) itemId)));

		mockMvc.perform(get("/api/listings/search").param("tag", "cam"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		// 4. Retrieve listing through its owner
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", profileId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id", is((int) itemId)))
				.andExpect(jsonPath("$[0].assetName", is("Camera CAM-014")));
	}

	@Test
	void profileCrudPutVsPatchAndConflictAndValidationErrors() throws Exception {
		long id1 = createProfile("Robotics Desk", "robotics@example.test", "Robots and sensors", "[\"robotics\", \"sensors\"]");
		createProfile("Audio Desk", "audio@example.test", "Microphones", "[\"audio\"]");

		// GET all and GET by ID
		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)));

		mockMvc.perform(get("/api/profiles/{id}", id1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.deskName", is("Robotics Desk")));

		// Duplicate email (case-insensitive) -> 409 Conflict
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": "Another Desk",
								  "email": "ROBOTICS@example.test",
								  "equipmentSummary": "Duplicate email",
								  "tags": ["robotics"]
								}
								"""))
				.andExpect(status().isConflict());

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

		// PATCH explicit null on tags clears tags to []
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tags": null
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andExpect(jsonPath("$.deskName", is("Robotics & Mechatronics Desk")));

		// PATCH explicit null on required scalar field -> 400 Bad Request
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": null
								}
								"""))
				.andExpect(status().isBadRequest());

		// PATCH conflicting email belonging to another profile -> 409 Conflict
		mockMvc.perform(patch("/api/profiles/{id}", id1)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "AUDIO@example.test"
								}
								"""))
				.andExpect(status().isConflict());

		// Invalid input -> 400 Bad Request
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "deskName": "",
								  "email": "not-an-email",
								  "equipmentSummary": "Test"
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
				.andExpect(status().isBadRequest());

		// Missing profile -> 404 Not Found
		mockMvc.perform(get("/api/profiles/999999"))
				.andExpect(status().isNotFound());
	}

	@Test
	void equipmentItemCrudPutVsPatchAndOwnerChecks() throws Exception {
		long deskA = createProfile("Desk A", "deska@example.test", "AV gear", "[\"av\"]");
		long deskB = createProfile("Desk B", "deskb@example.test", "Lab gear", "[\"lab\"]");

		// Existing owner with 0 listings returns 200 OK []
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", deskA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		// Unknown owner on by-owner -> 404 Not Found
		mockMvc.perform(get("/api/listings/by-owner/999999"))
				.andExpect(status().isNotFound());

		// Create listing under unknown owner -> 404 Not Found
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "assetName": "Orphan Unit",
								  "description": "No desk",
								  "tags": ["misc"],
								  "ownerId": 999999
								}
								"""))
				.andExpect(status().isNotFound());

		// Create valid listing
		long itemId = createItem("Zoom H6 Recorder", "Portable 6-track audio recorder", "[\"audio\", \"recorder\"]", deskA);

		// GET all & by ID
		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));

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
				.andExpect(status().isBadRequest());

		// PATCH unknown ownerId -> 404 Not Found
		mockMvc.perform(patch("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "ownerId": 999999
								}
								"""))
				.andExpect(status().isNotFound());

		// PATCH explicit null on tags clears tags
		mockMvc.perform(patch("/api/listings/{id}", itemId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tags": null
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)));

		// Missing listing -> 404 Not Found
		mockMvc.perform(get("/api/listings/999999"))
				.andExpect(status().isNotFound());
	}

	@Test
	void repositoryDistinctTagQueriesReturnEachRecordOnce() throws Exception {
		long profileId = createProfile("Multi-tag Desk", "multi@example.test", "Mixed items", "[\"Media\", \"audio\"]");
		createItem("Tripod", "Carbon tripod", "[\"camera\", \"support\"]", profileId);

		// Calling custom JPQL repository methods directly
		var profiles = profileRepository.findDistinctByTag("media");
		var items = itemRepository.findDistinctByTag("CAMERA");
		var byOwner = itemRepository.findByOwner_Id(profileId);
		var byEmail = profileRepository.findByEmailIgnoreCase("MULTI@EXAMPLE.TEST");

		org.junit.jupiter.api.Assertions.assertEquals(1, profiles.size());
		org.junit.jupiter.api.Assertions.assertEquals(1, items.size());
		org.junit.jupiter.api.Assertions.assertEquals(1, byOwner.size());
		org.junit.jupiter.api.Assertions.assertTrue(byEmail.isPresent());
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
