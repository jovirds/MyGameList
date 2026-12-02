package br.com.jovirds.repository;

import br.com.jovirds.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByAuthorIgnoreCase(String author);

    Page<Review> findByGameId(Long gameId, Pageable pageable);
}
