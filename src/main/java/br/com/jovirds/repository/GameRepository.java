package br.com.jovirds.repository;

import br.com.jovirds.model.Game;
import br.com.jovirds.repository.projection.DeveloperRankingProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GameRepository extends JpaRepository<Game, Long> {

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Game g SET g.finished = NOT g.finished WHERE g.id =:id")
    void finishGame(@Param("id") Long id);

    @Query("SELECT g FROM Game g WHERE LOWER(g.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    Page<Game> findGamesByName(@Param("name") String name, Pageable pageable);

    @Query(
            value = """
                    SELECT g.developer AS developer,
                           COUNT(g.id) AS gamesCount,
                           AVG(g.star_rating * 1.0) AS averageRating
                    FROM game g
                    WHERE g.finished = TRUE
                      AND g.star_rating IS NOT NULL
                    GROUP BY g.developer
                    HAVING COUNT(g.id) >= :minGames
                    ORDER BY AVG(g.star_rating * 1.0) DESC, COUNT(g.id) DESC, g.developer ASC
                    """,
            countQuery = """
                    SELECT COUNT(*)
                    FROM (
                        SELECT g.developer
                        FROM game g
                        WHERE g.finished = TRUE
                          AND g.star_rating IS NOT NULL
                        GROUP BY g.developer
                        HAVING COUNT(g.id) >= :minGames
                    ) AS developer_ranking
                    """,
            nativeQuery = true
    )
    Page<DeveloperRankingProjection> findDeveloperRanking(@Param("minGames") Integer minGames, Pageable pageable);

}
