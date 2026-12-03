package br.com.jovirds.controllers;

import br.com.jovirds.controllers.docs.GameControllerDocsV2;
import br.com.jovirds.data.dto.V2.CollectionRequestDTO;
import br.com.jovirds.data.dto.V2.CollectionResponseDTO;
import br.com.jovirds.data.dto.V2.GameDTOV2;
import br.com.jovirds.service.CollectionService;
import br.com.jovirds.service.GameService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("api/game/v2")
@Tag(name = "Games V2", description = "Endpoints for Managing Games V2 with Star Rating")
public class GameControllerV2 implements GameControllerDocsV2 {

    @Autowired
    private GameService gameService;

    @Autowired
    private CollectionService collectionService;

    @GetMapping(
            produces = {
                    MediaType.APPLICATION_JSON_VALUE,
                    MediaType.APPLICATION_XML_VALUE,
                    MediaType.APPLICATION_YAML_VALUE
            })
    @Override
    public PagedModel<EntityModel<GameDTOV2>> findAllV2(
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "12") Integer size,
            @RequestParam(value = "direction", defaultValue = "asc") String direction
    ) {
        var sortDirection = "desc".equalsIgnoreCase(direction) ? Direction.DESC : Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, "name","id"));
        return gameService.findAllV2(pageable);
    }

    @GetMapping(value = "/{id}",
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE})
    @Override
    public GameDTOV2 findByIdV2(@PathVariable("id") Long id) { 
        return gameService.findByIdV2(id); 
    }

    @GetMapping(value = "/findGameByName/{name}",
            produces = {
                    MediaType.APPLICATION_JSON_VALUE,
                    MediaType.APPLICATION_XML_VALUE,
                    MediaType.APPLICATION_YAML_VALUE
            })
    @Override
    public PagedModel<EntityModel<GameDTOV2>> findByNameV2(
            @PathVariable("name") String name,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "12") Integer size,
            @RequestParam(value = "direction", defaultValue = "asc") String direction
    ) {
        var sortDirection = "desc".equalsIgnoreCase(direction) ? Direction.DESC : Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, "name", "id"));
        return gameService.findByNameV2(name, pageable);
    }

    @PostMapping(
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE},
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE}
    )
    @Override
    public GameDTOV2 createV2(@RequestBody GameDTOV2 game) { 
        return gameService.createv2(game); 
    }

    @PutMapping(
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE},
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE}
    )
    @Override
    public GameDTOV2 updateV2(@RequestBody GameDTOV2 game) { 
        return gameService.updatev2(game); 
    }

    @PostMapping(
            value = "/collections",
            consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE},
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE}
    )
    @Override
    public ResponseEntity<CollectionResponseDTO> createCollection(@Valid @RequestBody CollectionRequestDTO collection) {
        CollectionResponseDTO created = collectionService.createCollection(collection);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{collectionId}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping(
            value = "/collections/{collectionId}/games/{gameId}",
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE}
    )
    @Override
    public ResponseEntity<CollectionResponseDTO> addGameToCollection(
            @PathVariable("collectionId") Long collectionId,
            @PathVariable("gameId") Long gameId
    ) {
        return ResponseEntity.ok(collectionService.addGameToCollection(collectionId, gameId));
    }

    @DeleteMapping(value = "/collections/{collectionId}/games/{gameId}")
    @Override
    public ResponseEntity<Void> removeGameFromCollection(
            @PathVariable("collectionId") Long collectionId,
            @PathVariable("gameId") Long gameId
    ) {
        collectionService.removeGameFromCollection(collectionId, gameId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(
            value = "/collections/{collectionId}",
            produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE, MediaType.APPLICATION_YAML_VALUE}
    )
    @Override
    public CollectionResponseDTO getCollection(@PathVariable("collectionId") Long collectionId) {
        return collectionService.getCollection(collectionId);
    }
}
