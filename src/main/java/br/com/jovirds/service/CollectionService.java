package br.com.jovirds.service;

import br.com.jovirds.controllers.GameControllerV2;
import br.com.jovirds.data.dto.V2.CollectionRequestDTO;
import br.com.jovirds.data.dto.V2.CollectionResponseDTO;
import br.com.jovirds.data.dto.V2.GameDTOV2;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Service
public class CollectionService {

    public static final int MAX_GAMES_PER_COLLECTION = 50;

    @Autowired
    private GameCollectionRepository collectionRepository;

    @Autowired
    private CollectionGameRepository collectionGameRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private GameMapper gameMapper;

    @Transactional
    public CollectionResponseDTO createCollection(CollectionRequestDTO request) {
        if (collectionRepository.existsByNameIgnoreCase(request.getName())) {
            throw new ConflictException("Collection name already exists");
        }

        GameCollection collection = new GameCollection();
        collection.setName(request.getName());
        collection.setDescription(request.getDescription());

        GameCollection saved = collectionRepository.save(collection);
        return toDTO(saved);
    }

    @Transactional
    public CollectionResponseDTO addGameToCollection(Long collectionId, Long gameId) {
        GameCollection collection = collectionRepository.findByIdWithGames(collectionId)
                .orElseThrow(() -> new ResourceNotFoundException("No records found for this collection ID"));

        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new ResourceNotFoundException("No records found for this game ID"));

        boolean alreadyPresent = collection.getItems().stream()
                .anyMatch(item -> item.getGame().getId().equals(gameId));
        if (alreadyPresent) {
            return toDTO(collection);
        }

        if (collection.getItems().size() >= MAX_GAMES_PER_COLLECTION) {
            throw new BadRequestException("Collection has reached the maximum limit of " + MAX_GAMES_PER_COLLECTION + " games");
        }

        CollectionGame item = new CollectionGame(collection, game, Instant.now());
        collection.getItems().add(item);
        collectionRepository.save(collection);

        return toDTO(collection);
    }

    @Transactional
    public void removeGameFromCollection(Long collectionId, Long gameId) {
        if (!collectionRepository.existsById(collectionId)) {
            throw new ResourceNotFoundException("No records found for this collection ID");
        }
        if (!gameRepository.existsById(gameId)) {
            throw new ResourceNotFoundException("No records found for this game ID");
        }

        CollectionGame item = collectionGameRepository.findByIdCollectionIdAndIdGameId(collectionId, gameId)
                .orElseThrow(() -> new ResourceNotFoundException("Game is not in this collection"));

        collectionGameRepository.delete(item);
    }

    @Transactional(readOnly = true)
    public CollectionResponseDTO getCollection(Long collectionId) {
        GameCollection collection = collectionRepository.findByIdWithGames(collectionId)
                .orElseThrow(() -> new ResourceNotFoundException("No records found for this collection ID"));
        return toDTO(collection);
    }

    private CollectionResponseDTO toDTO(GameCollection collection) {
        List<GameDTOV2> games = collection.getItems().stream()
                .sorted(Comparator.comparing(CollectionGame::getAddedAt)
                        .thenComparing(item -> item.getGame().getId()))
                .map(item -> {
                    GameDTOV2 gameDto = gameMapper.convertEntityToDTOV2(item.getGame());
                    gameDto.add(linkTo(methodOn(GameControllerV2.class).findByIdV2(gameDto.getId())).withSelfRel().withType("GET"));
                    return gameDto;
                })
                .toList();

        CollectionResponseDTO dto = new CollectionResponseDTO();
        dto.setId(collection.getId());
        dto.setName(collection.getName());
        dto.setDescription(collection.getDescription());
        dto.setGamesCount(games.size());
        dto.setGames(games);
        addHateoasLinks(dto);
        return dto;
    }

    private void addHateoasLinks(CollectionResponseDTO dto) {
        dto.add(linkTo(methodOn(GameControllerV2.class).getCollection(dto.getId())).withSelfRel().withType("GET"));
        dto.add(linkTo(methodOn(GameControllerV2.class).findAllV2(0, 12, "asc")).withRel("games").withType("GET"));
    }
}
