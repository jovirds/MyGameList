package br.com.jovirds.repository;

import br.com.jovirds.model.CollectionGame;
import br.com.jovirds.model.CollectionGameId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CollectionGameRepository extends JpaRepository<CollectionGame, CollectionGameId> {

    Optional<CollectionGame> findByIdCollectionIdAndIdGameId(Long collectionId, Long gameId);

    void deleteByIdGameId(Long gameId);
}
