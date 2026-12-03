package br.com.jovirds.repository;

import br.com.jovirds.model.GameCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GameCollectionRepository extends JpaRepository<GameCollection, Long> {

    boolean existsByNameIgnoreCase(String name);

    @Query("SELECT DISTINCT c FROM GameCollection c " +
           "LEFT JOIN FETCH c.items ci " +
           "LEFT JOIN FETCH ci.game " +
           "WHERE c.id = :id " +
           "ORDER BY ci.addedAt ASC, ci.game.id ASC")
    Optional<GameCollection> findByIdWithGames(@Param("id") Long id);
}
