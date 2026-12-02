package br.com.jovirds.integrationtest.controllers.game.withjson;

import br.com.jovirds.integrationtest.testcontainers.AbstractIntegrationTest;
import br.com.jovirds.model.Game;
import br.com.jovirds.repository.GameRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GameControllerV2RankingTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private final List<Game> seededGames = new ArrayList<>();

    @BeforeEach
    void setUp() {
        seededGames.clear();

        // Alpha: 3 finished rated games (4, 5, 5) -> avg 4.7, count 3
        // + 1 unfinished rated game (1) -> ignored
        // + 1 finished unrated game (null) -> ignored
        saveGame("Alpha", "Alpha Game 1", 2020L, 4L, true);
        saveGame("Alpha", "Alpha Game 2", 2021L, 5L, true);
        saveGame("Alpha", "Alpha Game 3", 2022L, 5L, true);
        saveGame("Alpha", "Alpha Unfinished", 2023L, 1L, false);
        saveGame("Alpha", "Alpha Unrated", 2024L, null, true);

        // Beta: 2 finished rated games (5, 5) -> avg 5.0, count 2
        saveGame("Beta", "Beta Game 1", 2020L, 5L, true);
        saveGame("Beta", "Beta Game 2", 2021L, 5L, true);

        // Gamma: 3 finished rated games (4, 4, 4) -> avg 4.0, count 3
        saveGame("Gamma", "Gamma Game 1", 2020L, 4L, true);
        saveGame("Gamma", "Gamma Game 2", 2021L, 4L, true);
        saveGame("Gamma", "Gamma Game 3", 2022L, 4L, true);

        // Delta: 2 finished rated games (4, 4) -> avg 4.0, count 2 (tie with Gamma on avg, loses on count)
        saveGame("Delta", "Delta Game 1", 2020L, 4L, true);
        saveGame("Delta", "Delta Game 2", 2021L, 4L, true);

        // Epsilon: 2 finished rated games (4, 4) -> avg 4.0, count 2 (tie with Delta on avg and count, loses alphabetically)
        saveGame("Epsilon", "Epsilon Game 1", 2020L, 4L, true);
        saveGame("Epsilon", "Epsilon Game 2", 2021L, 4L, true);

        // Zeta: 1 finished rated game (5) -> avg 5.0, count 1 (excluded when minGames >= 2)
        saveGame("Zeta", "Zeta Game 1", 2020L, 5L, true);

        // UnrankedDev: only unfinished or unrated games -> never included
        saveGame("UnrankedDev", "Unfinished Only", 2020L, 5L, false);
        saveGame("UnrankedDev", "Unrated Only", 2021L, null, true);
    }

    @Test
    void rankingFiltersOrdersRoundsAndCountsDevelopers() throws Exception {
        String body = mockMvc.perform(get("/api/game/v2/ranking")
                        .param("minGames", "1")
                        .param("page", "0")
                        .param("size", "12")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode root = objectMapper.readTree(body);
        JsonNode developers = root.path("_embedded").path("developers");

        assertEquals(6, developers.size());
        assertEquals(6, root.path("page").path("totalElements").asInt());
        assertEquals(1, root.path("page").path("totalPages").asInt());

        // Expected order: Beta (5.0, 2), Zeta (5.0, 1), Alpha (4.7, 3), Gamma (4.0, 3), Delta (4.0, 2), Epsilon (4.0, 2)
        assertEquals("Beta", developers.get(0).path("developer").asText());
        assertEquals(2L, developers.get(0).path("gamesCount").asLong());
        assertEquals(5.0, developers.get(0).path("averageRating").asDouble());

        assertEquals("Zeta", developers.get(1).path("developer").asText());
        assertEquals(1L, developers.get(1).path("gamesCount").asLong());
        assertEquals(5.0, developers.get(1).path("averageRating").asDouble());

        assertEquals("Alpha", developers.get(2).path("developer").asText());
        assertEquals(3L, developers.get(2).path("gamesCount").asLong());
        assertEquals(4.7, developers.get(2).path("averageRating").asDouble());

        assertEquals("Gamma", developers.get(3).path("developer").asText());
        assertEquals(3L, developers.get(3).path("gamesCount").asLong());
        assertEquals(4.0, developers.get(3).path("averageRating").asDouble());

        assertEquals("Delta", developers.get(4).path("developer").asText());
        assertEquals(2L, developers.get(4).path("gamesCount").asLong());
        assertEquals(4.0, developers.get(4).path("averageRating").asDouble());

        assertEquals("Epsilon", developers.get(5).path("developer").asText());
        assertEquals(2L, developers.get(5).path("gamesCount").asLong());
        assertEquals(4.0, developers.get(5).path("averageRating").asDouble());

        String selfHref = root.path("_links").path("self").path("href").asText();
        assertTrue(selfHref.contains("/api/game/v2/ranking"));
        assertTrue(selfHref.contains("minGames=1"));
        assertTrue(selfHref.contains("page=0"));
        assertTrue(selfHref.contains("size=12"));
    }

    @Test
    void rankingAppliesMinGamesAndPaginatesWithoutDuplicatesOrGaps() throws Exception {
        List<String> collected = new ArrayList<>();
        int totalPages = 3;

        for (int page = 0; page < totalPages; page++) {
            String body = mockMvc.perform(get("/api/game/v2/ranking")
                            .param("minGames", "2")
                            .param("page", String.valueOf(page))
                            .param("size", "2")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            JsonNode root = objectMapper.readTree(body);
            assertEquals(5, root.path("page").path("totalElements").asInt());
            assertEquals(3, root.path("page").path("totalPages").asInt());

            for (JsonNode item : root.path("_embedded").path("developers")) {
                collected.add(item.path("developer").asText());
            }
        }

        assertEquals(List.of("Beta", "Alpha", "Gamma", "Delta", "Epsilon"), collected);
    }

    @Test
    void rankingReturnsBadRequestInStandardFormatForInvalidParams() throws Exception {
        String[][] invalidCases = {
                {"1", "-1", "12"},
                {"1", "0", "0"},
                {"1", "0", "101"},
                {"0", "0", "12"}
        };

        for (String[] params : invalidCases) {
            String body = mockMvc.perform(get("/api/game/v2/ranking")
                            .param("minGames", params[0])
                            .param("page", params[1])
                            .param("size", params[2])
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            JsonNode error = objectMapper.readTree(body);
            assertTrue(error.hasNonNull("timestamp"));
            assertTrue(error.hasNonNull("message"));
            assertTrue(error.hasNonNull("details"));
        }
    }

    @AfterEach
    void tearDown() {
        gameRepository.deleteAll(seededGames);
    }

    private void saveGame(String developer, String name, Long year, Long starRating, Boolean finished) {
        Game game = new Game();
        game.setDeveloper(developer);
        game.setName(name);
        game.setYear(year);
        game.setStarRating(starRating);
        game.setFinished(finished);
        seededGames.add(gameRepository.save(game));
    }
}
