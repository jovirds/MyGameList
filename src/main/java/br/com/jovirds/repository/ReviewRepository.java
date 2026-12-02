package br.com.jovirds.repository;

import br.com.jovirds.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByGameIdAndAuthorIgnoreCase(Long gameId, String author);

    Page<Review> findByGameId(Long gameId, Pageable pageable);
}
