package br.com.jovirds.integrationtest.controllers.game.withjson;

import br.com.jovirds.configs.TestConfigs;
import br.com.jovirds.integrationtest.dto.GameDTO;
import br.com.jovirds.integrationtest.testcontainers.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CollectionControllerV2Test extends AbstractIntegrationTest {

    private static RequestSpecification specV2;
    private static RequestSpecification specV1;
    private static ObjectMapper objectMapper;
    private static Long collectionId;
    private static Long secondCollectionId;
    private static final List<Long> createdGameIds = new ArrayList<>();

    @BeforeAll
    static void setUp() {
        objectMapper = new ObjectMapper();

        specV2 = new RequestSpecBuilder()
                .addHeader(TestConfigs.HEADER_PARAM_ORIGIN, TestConfigs.ORIGIN_8080)
                .setBasePath("/api/game/v2")
                .setPort(TestConfigs.SERVER_PORT)
                .build();

        specV1 = new RequestSpecBuilder()
                .addHeader(TestConfigs.HEADER_PARAM_ORIGIN, TestConfigs.ORIGIN_8080)
                .setBasePath("/api/game/v1")
                .setPort(TestConfigs.SERVER_PORT)
                .build();
    }

    @Test
    @Order(0)
    void setupGames() throws Exception {
        for (int i = 1; i <= 51; i++) {
            GameDTO game = new GameDTO();
            game.setName("Collection Game " + i);
            game.setDeveloper("Studio " + i);
            game.setYear(2020L + (i % 5));
            game.setFinished(i % 2 == 0);

            String body = given(specV1)
                    .contentType(MediaType.APPLICATION_JSON_VALUE)
                    .body(game)
                    .when().post()
                    .then().statusCode(200)
                    .extract().body().asString();
            createdGameIds.add(objectMapper.readTree(body).get("id").asLong());
        }
        assertEquals(51, createdGameIds.size());
    }

    @Test
    @Order(1)
    void createCollectionReturns201LocationAndV2Links() throws Exception {
        String payload = """
                {
                  "name": "Clássicos",
                  "description": "Jogos que marcaram época"
                }
                """;

        var response = given(specV2)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(payload)
                .when()
                .post("/collections")
                .then()
                .statusCode(201)
                .extract().response();

        collectionId = objectMapper.readTree(response.getBody().asString()).get("id").asLong();
        String location = response.getHeader("Location");
        assertNotNull(location);
        assertTrue(location.endsWith("/api/game/v2/collections/" + collectionId));

        JsonNode json = objectMapper.readTree(response.getBody().asString());
        assertEquals("Clássicos", json.get("name").asText());
        assertEquals("Jogos que marcaram época", json.get("description").asText());
        assertEquals(0, json.get("gamesCount").asInt());
        assertTrue(json.get("games").isArray());
        assertEquals(0, json.get("games").size());

        JsonNode links = json.get("_links");
        assertTrue(links.get("self").get("href").asText().endsWith("/api/game/v2/collections/" + collectionId));
        assertTrue(links.get("games").get("href").asText().contains("/api/game/v2"));
    }

    @Test
    @Order(2)
    void createCollectionInvalidFieldsReturn400AndDuplicateNameReturns409() throws Exception {
        List<Map<String, Object>> invalidPayloads = List.of(
                Map.of("name", "   "),
                Map.of("name", "AB"),
                Map.of("name", "A".repeat(61)),
                Map.of("name", " Clássicos"),
                Map.of("name", "Clássicos "),
                Map.of("name", "Válida", "description", "D".repeat(256))
        );

        for (Map<String, Object> body : invalidPayloads) {
            String err = given(specV2)
                    .contentType(MediaType.APPLICATION_JSON_VALUE)
                    .body(body)
                    .when()
                    .post("/collections")
                    .then()
                    .statusCode(400)
                    .extract().body().asString();

            JsonNode errJson = objectMapper.readTree(err);
            assertTrue(errJson.has("timestamp"));
            assertTrue(errJson.has("message"));
            assertTrue(errJson.has("details"));
        }

        String conflictErr = given(specV2)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(Map.of("name", "CLÁSSICOS", "description", "Repetida"))
                .when()
                .post("/collections")
                .then()
                .statusCode(409)
                .extract().body().asString();

        JsonNode conflictJson = objectMapper.readTree(conflictErr);
        assertTrue(conflictJson.has("message"));
    }

    @Test
    @Order(3)
    void nonExistentCollectionOrGameReturns404OnAllEndpoints() {
        given(specV2).when().get("/collections/{id}", 999999L).then().statusCode(404);

        given(specV2).when().post("/collections/{cId}/games/{gId}", 999999L, createdGameIds.get(0)).then().statusCode(404);
        given(specV2).when().post("/collections/{cId}/games/{gId}", collectionId, 999999L).then().statusCode(404);

        given(specV2).when().delete("/collections/{cId}/games/{gId}", 999999L, createdGameIds.get(0)).then().statusCode(404);
        given(specV2).when().delete("/collections/{cId}/games/{gId}", collectionId, 999999L).then().statusCode(404);
    }

    @Test
    @Order(4)
    void addGameAndIdempotencyAndOrder() throws Exception {
        Long firstGame = createdGameIds.get(0);
        Long secondGame = createdGameIds.get(1);

        given(specV2)
                .when().post("/collections/{cId}/games/{gId}", collectionId, firstGame)
                .then().statusCode(200);

        given(specV2)
                .when().post("/collections/{cId}/games/{gId}", collectionId, secondGame)
                .then().statusCode(200);

        String duplicateBody = given(specV2)
                .when().post("/collections/{cId}/games/{gId}", collectionId, firstGame)
                .then().statusCode(200)
                .extract().body().asString();

        JsonNode json = objectMapper.readTree(duplicateBody);
        assertEquals(2, json.get("gamesCount").asInt());
        assertEquals(firstGame, json.get("games").get(0).get("id").asLong());
        assertEquals(secondGame, json.get("games").get(1).get("id").asLong());
        assertTrue(json.get("games").get(0).get("_links").get("self").get("href").asText().contains("/api/game/v2/" + firstGame));
    }

    @Test
    @Order(5)
    void collectionLimit50Rejects51stWith400AndAcceptsExistingWith200() throws Exception {
        for (int i = 2; i < 50; i++) {
            given(specV2)
                    .when().post("/collections/{cId}/games/{gId}", collectionId, createdGameIds.get(i))
                    .then().statusCode(200);
        }

        String getBody = given(specV2)
                .when().get("/collections/{cId}", collectionId)
                .then().statusCode(200)
                .extract().body().asString();
        assertEquals(50, objectMapper.readTree(getBody).get("gamesCount").asInt());

        given(specV2)
                .when().post("/collections/{cId}/games/{gId}", collectionId, createdGameIds.get(50))
                .then().statusCode(400);

        String existingBody = given(specV2)
                .when().post("/collections/{cId}/games/{gId}", collectionId, createdGameIds.get(0))
                .then().statusCode(200)
                .extract().body().asString();
        assertEquals(50, objectMapper.readTree(existingBody).get("gamesCount").asInt());
    }

    @Test
    @Order(6)
    void removeGameNotInCollectionReturns404AndRemoveAffectsOnlyTargetCollection() throws Exception {
        given(specV2)
                .when().delete("/collections/{cId}/games/{gId}", collectionId, createdGameIds.get(50))
                .then().statusCode(404);

        String secondBody = given(specV2)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(Map.of("name", "Favoritos", "description", "Segunda coleção"))
                .when().post("/collections")
                .then().statusCode(201)
                .extract().body().asString();
        secondCollectionId = objectMapper.readTree(secondBody).get("id").asLong();

        Long sharedGame = createdGameIds.get(0);
        given(specV2)
                .when().post("/collections/{cId}/games/{gId}", secondCollectionId, sharedGame)
                .then().statusCode(200);

        given(specV2)
                .when().delete("/collections/{cId}/games/{gId}", collectionId, sharedGame)
                .then().statusCode(204);

        String firstAfter = given(specV2).when().get("/collections/{cId}", collectionId)
                .then().statusCode(200).extract().body().asString();
        assertEquals(49, objectMapper.readTree(firstAfter).get("gamesCount").asInt());

        String secondAfter = given(specV2).when().get("/collections/{cId}", secondCollectionId)
                .then().statusCode(200).extract().body().asString();
        assertEquals(1, objectMapper.readTree(secondAfter).get("gamesCount").asInt());
    }

    @Test
    @Order(7)
    void deleteGameViaV1RemovesFromCollectionsWithoutDeletingCollections() throws Exception {
        Long sharedGame = createdGameIds.get(0);
        Long anotherGameInFirst = createdGameIds.get(1);

        given(specV1)
                .when().delete("/{id}", sharedGame)
                .then().statusCode(204);

        String secondAfterDelete = given(specV2).when().get("/collections/{cId}", secondCollectionId)
                .then().statusCode(200).extract().body().asString();
        assertEquals(0, objectMapper.readTree(secondAfterDelete).get("gamesCount").asInt());

        given(specV1)
                .when().delete("/{id}", anotherGameInFirst)
                .then().statusCode(204);

        String firstAfterDelete = given(specV2).when().get("/collections/{cId}", collectionId)
                .then().statusCode(200).extract().body().asString();
        assertEquals(48, objectMapper.readTree(firstAfterDelete).get("gamesCount").asInt());
    }

    @AfterAll
    static void cleanUp() {
        for (int i = 2; i < createdGameIds.size(); i++) {
            given(specV1)
                    .when().delete("/{id}", createdGameIds.get(i))
                    .then().statusCode(204);
        }
    }
}
