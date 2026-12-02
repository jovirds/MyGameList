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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ReviewControllerV2Test extends AbstractIntegrationTest {

    private static RequestSpecification specV2;
    private static RequestSpecification specV1;
    private static ObjectMapper objectMapper;
    private static Long gameId;
    private static Long secondGameId;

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
        GameDTO game1 = new GameDTO();
        game1.setName("Review Target Game 1");
        game1.setDeveloper("Dev Studio");
        game1.setYear(2024L);
        game1.setFinished(false);

        String body1 = given(specV1)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(game1)
                .when().post()
                .then().statusCode(200)
                .extract().body().asString();
        gameId = objectMapper.readTree(body1).get("id").asLong();

        GameDTO game2 = new GameDTO();
        game2.setName("Review Target Game 2");
        game2.setDeveloper("Dev Studio");
        game2.setYear(2025L);
        game2.setFinished(false);

        String body2 = given(specV1)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(game2)
                .when().post()
                .then().statusCode(200)
                .extract().body().asString();
        secondGameId = objectMapper.readTree(body2).get("id").asLong();

        assertTrue(gameId > 0);
        assertTrue(secondGameId > 0);
    }

    @Test
    @Order(1)
    void createValidReviewReturns201LocationAndV2Links() throws Exception {
        String payload = """
                {
                  "author": "Ana",
                  "rating": 4,
                  "comment": "Ótimo jogo",
                  "created_at": "2000-01-01T00:00:00Z"
                }
                """;

        var response = given(specV2)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(payload)
                .when()
                .post("/{id}/reviews", gameId)
                .then()
                .statusCode(201)
                .extract().response();

        String location = response.getHeader("Location");
        assertNotNull(location);
        assertTrue(location.contains("/api/game/v2/" + gameId + "/reviews/"));

        JsonNode json = objectMapper.readTree(response.getBody().asString());
        assertTrue(json.get("id").asLong() > 0);
        assertEquals("Ana", json.get("author").asText());
        assertEquals(4, json.get("rating").asInt());
        assertEquals("Ótimo jogo", json.get("comment").asText());

        Instant createdAt = Instant.parse(json.get("created_at").asText());
        assertTrue(createdAt.isAfter(Instant.parse("2020-01-01T00:00:00Z")));

        JsonNode links = json.get("_links");
        assertTrue(links.get("self").get("href").asText().contains("/api/game/v2/" + gameId + "/reviews/"));
        assertTrue(links.get("game").get("href").asText().endsWith("/api/game/v2/" + gameId));
    }

    @Test
    @Order(2)
    void nonExistentGameReturns404OnPostAndGet() throws Exception {
        String payload = """
                { "author": "Carlos", "rating": 5 }
                """;

        String postError = given(specV2)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .body(payload)
                .when()
                .post("/{id}/reviews", 999999L)
                .then()
                .statusCode(404)
                .extract().body().asString();
        assertTrue(objectMapper.readTree(postError).has("message"));

        String getError = given(specV2)
                .when()
                .get("/{id}/reviews", 999999L)
                .then()
                .statusCode(404)
                .extract().body().asString();
        assertTrue(objectMapper.readTree(getError).has("message"));
    }

    @Test
    @Order(3)
    void invalidRequestFieldsReturn400() throws Exception {
        List<Map<String, Object>> invalidPayloads = List.of(
                Map.of("author", "   ", "rating", 3),
                Map.of("author", "A", "rating", 3),
                Map.of("author", " Ana", "rating", 3),
                Map.of("author", "Ana ", "rating", 3),
                Map.of("author", "A".repeat(51), "rating", 3),
                Map.of("author", "ValidUser", "rating", 0),
                Map.of("author", "ValidUser", "rating", 6),
                Map.of("author", "ValidUser", "rating", 4, "comment", "C".repeat(501))
        );

        for (Map<String, Object> body : invalidPayloads) {
            String err = given(specV2)
                    .contentType(MediaType.APPLICATION_JSON_VALUE)
                    .body(body)
                    .when()
                    .post("/{id}/reviews", gameId)
                    .then()
                    .statusCode(400)
                    .extract().body().asString();

            JsonNode errJson = objectMapper.readTree(err);
            assertTrue(errJson.has("timestamp"));
            assertTrue(errJson.has("message"));
            assertTrue(errJson.has("details"));
        }
    }

    @Test
    @Order(4)
    void invalidPaginationParametersReturn400() {
        given(specV2).queryParam("page", -1).queryParam("size", 10)
                .when().get("/{id}/reviews", gameId)
                .then().statusCode(400);

        given(specV2).queryParam("page", 0).queryParam("size", 0)
                .when().get("/{id}/reviews", gameId)
                .then().statusCode(400);

        given(specV2).queryParam("page", 0).queryParam("size", 101)
                .when().get("/{id}/reviews", gameId)
                .then().statusCode(400);
    }
}
