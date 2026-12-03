package br.com.jovirds.unitests.service;

import br.com.jovirds.data.dto.V2.CollectionRequestDTO;
import br.com.jovirds.data.dto.V2.CollectionResponseDTO;
import br.com.jovirds.exception.BadRequestException;
import br.com.jovirds.exception.ConflictException;
import br.com.jovirds.exception.ResourceNotFoundException;
import br.com.jovirds.mapper.custom.GameMapper;
import br.com.jovirds.model.CollectionGame;
import br.com.jovirds.model.Game;
import br.com.jovirds.model.GameCollection;
import br.com.jovirds.repository.CollectionGameRepository;
import br.com.jovirds.repository.GameCollectionRepository;
import br.com.jovirds.repository.GameRepository;
import br.com.jovirds.service.CollectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CollectionServiceTest {

    @InjectMocks
    private CollectionService service;

    @Mock
    private GameCollectionRepository collectionRepository;

    @Mock
    private CollectionGameRepository collectionGameRepository;

    @Mock
    private GameRepository gameRepository;

    @Spy
    private GameMapper gameMapper = new GameMapper();

    private GameCollection collection;
    private Game game;

    @BeforeEach
    void setUp() {
        collection = new GameCollection();
        collection.setId(1L);
        collection.setName("Clássicos");
        collection.setDescription("Jogos que marcaram época");

        game = new Game();
        game.setId(10L);
        game.setName("Zelda");
        game.setDeveloper("Nintendo");
        game.setYear(1986L);
        game.setStarRating(5L);
        game.setFinished(true);
    }

    @Test
    void createCollectionSuccess() {
        CollectionRequestDTO request = new CollectionRequestDTO("Clássicos", "Jogos que marcaram época");
        when(collectionRepository.existsByNameIgnoreCase("Clássicos")).thenReturn(false);
        when(collectionRepository.save(any(GameCollection.class))).thenAnswer(invocation -> {
            GameCollection c = invocation.getArgument(0);
            c.setId(1L);
            return c;
        });

        CollectionResponseDTO result = service.createCollection(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Clássicos", result.getName());
        assertEquals(0, result.getGamesCount());
        assertTrue(result.getGames().isEmpty());
        assertTrue(result.getLinks().stream()
                .anyMatch(l -> l.getRel().value().equals("self") && l.getHref().endsWith("/api/game/v2/collections/1")));
        assertTrue(result.getLinks().stream()
                .anyMatch(l -> l.getRel().value().equals("games") && l.getHref().contains("/api/game/v2")));
    }

    @Test
    void createCollectionDuplicateNameThrowsConflict() {
        CollectionRequestDTO request = new CollectionRequestDTO("clássicos", null);
        when(collectionRepository.existsByNameIgnoreCase("clássicos")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createCollection(request));
        verify(collectionRepository, never()).save(any());
    }

    @Test
    void addGameToCollectionIdempotentWhenAlreadyPresentEvenAtLimit() {
        Instant now = Instant.now();
        for (long i = 1; i <= CollectionService.MAX_GAMES_PER_COLLECTION; i++) {
            Game g = new Game();
            g.setId(i);
            g.setName("Game " + i);
            g.setDeveloper("Dev");
            g.setYear(2020L);
            g.setFinished(false);
            collection.getItems().add(new CollectionGame(collection, g, now.plusSeconds(i)));
        }

        Game existingGame = collection.getItems().get(0).getGame();
        when(collectionRepository.findByIdWithGames(1L)).thenReturn(Optional.of(collection));
        when(gameRepository.findById(1L)).thenReturn(Optional.of(existingGame));

        CollectionResponseDTO result = service.addGameToCollection(1L, 1L);

        assertEquals(CollectionService.MAX_GAMES_PER_COLLECTION, result.getGamesCount());
        verify(collectionRepository, never()).save(any());
    }

    @Test
    void addGameToCollectionExceedingLimitThrowsBadRequest() {
        Instant now = Instant.now();
        for (long i = 1; i <= CollectionService.MAX_GAMES_PER_COLLECTION; i++) {
            Game g = new Game();
            g.setId(i);
            g.setName("Game " + i);
            g.setDeveloper("Dev");
            g.setYear(2020L);
            g.setFinished(false);
            collection.getItems().add(new CollectionGame(collection, g, now.plusSeconds(i)));
        }

        Game extraGame = new Game();
        extraGame.setId(99L);
        extraGame.setName("Extra");
        extraGame.setDeveloper("Dev");
        extraGame.setYear(2024L);
        extraGame.setFinished(false);

        when(collectionRepository.findByIdWithGames(1L)).thenReturn(Optional.of(collection));
        when(gameRepository.findById(99L)).thenReturn(Optional.of(extraGame));

        assertThrows(BadRequestException.class, () -> service.addGameToCollection(1L, 99L));
        verify(collectionRepository, never()).save(any());
    }

    @Test
    void getCollectionOrdersByAddedAtThenGameId() {
        Instant sameTime = Instant.parse("2026-01-01T10:00:00Z");
        Game g20 = new Game();
        g20.setId(20L);
        g20.setName("B");
        g20.setDeveloper("Dev");
        g20.setYear(2020L);
        g20.setFinished(false);

        Game g5 = new Game();
        g5.setId(5L);
        g5.setName("A");
        g5.setDeveloper("Dev");
        g5.setYear(2020L);
        g5.setFinished(false);

        Game g1 = new Game();
        g1.setId(1L);
        g1.setName("First");
        g1.setDeveloper("Dev");
        g1.setYear(2019L);
        g1.setFinished(true);

        collection.getItems().add(new CollectionGame(collection, g20, sameTime));
        collection.getItems().add(new CollectionGame(collection, g5, sameTime));
        collection.getItems().add(new CollectionGame(collection, g1, sameTime.minusSeconds(10)));

        when(collectionRepository.findByIdWithGames(1L)).thenReturn(Optional.of(collection));

        CollectionResponseDTO result = service.getCollection(1L);

        assertEquals(3, result.getGamesCount());
        assertEquals(1L, result.getGames().get(0).getId());
        assertEquals(5L, result.getGames().get(1).getId());
        assertEquals(20L, result.getGames().get(2).getId());
    }

    @Test
    void removeGameNotInCollectionThrowsNotFound() {
        when(collectionRepository.existsById(1L)).thenReturn(true);
        when(gameRepository.existsById(10L)).thenReturn(true);
        when(collectionGameRepository.findByIdCollectionIdAndIdGameId(1L, 10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.removeGameFromCollection(1L, 10L));
        verify(collectionGameRepository, never()).delete(any());
    }
}
