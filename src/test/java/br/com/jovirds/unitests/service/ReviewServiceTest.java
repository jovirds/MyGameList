package br.com.jovirds.unitests.service;

import br.com.jovirds.data.dto.V2.ReviewRequestDTO;
import br.com.jovirds.data.dto.V2.ReviewResponseDTO;
import br.com.jovirds.exception.BadRequestException;
import br.com.jovirds.exception.ConflictException;
import br.com.jovirds.exception.ResourceNotFoundException;
import br.com.jovirds.model.Game;
import br.com.jovirds.model.Review;
import br.com.jovirds.repository.GameRepository;
import br.com.jovirds.repository.ReviewRepository;
import br.com.jovirds.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @InjectMocks
    private ReviewService service;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private PagedResourcesAssembler<ReviewResponseDTO> assembler;

    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setId(1L);
        game.setName("Zelda");
        game.setDeveloper("Nintendo");
        game.setYear(1986L);
        game.setFinished(false);
    }

    @Test
    void createReviewSuccess() {
        ReviewRequestDTO request = new ReviewRequestDTO("Ana", 5, "Great game");
        when(gameRepository.findById(1L)).thenReturn(Optional.of(game));
        when(reviewRepository.existsByGameIdAndAuthorIgnoreCase(1L, "Ana")).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review r = invocation.getArgument(0);
            r.setId(10L);
            return r;
        });

        ReviewResponseDTO result = service.createReview(1L, request);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals("Ana", result.getAuthor());
        assertEquals(5, result.getRating());
        assertEquals("Great game", result.getComment());
        assertNotNull(result.getCreatedAt());
        assertTrue(result.getLinks().stream()
                .anyMatch(l -> l.getRel().value().equals("self") && l.getHref().contains("/api/game/v2/1/reviews/10")));
        assertTrue(result.getLinks().stream()
                .anyMatch(l -> l.getRel().value().equals("game") && l.getHref().endsWith("/api/game/v2/1")));
    }

    @Test
    void createReviewGameNotFound() {
        ReviewRequestDTO request = new ReviewRequestDTO("Ana", 4, null);
        when(gameRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.createReview(99L, request));
    }

    @Test
    void createReviewDuplicateAuthorThrowsConflict() {
        ReviewRequestDTO request = new ReviewRequestDTO("ana", 4, null);
        when(gameRepository.findById(1L)).thenReturn(Optional.of(game));
        when(reviewRepository.existsByGameIdAndAuthorIgnoreCase(1L, "ana")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createReview(1L, request));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void findByGameIdGameNotFound() {
        when(gameRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.findByGameId(99L, 0, 12));
    }

    @Test
    void findByGameIdInvalidPagination() {
        assertThrows(BadRequestException.class, () -> service.findByGameId(1L, -1, 12));
        assertThrows(BadRequestException.class, () -> service.findByGameId(1L, 0, 0));
        assertThrows(BadRequestException.class, () -> service.findByGameId(1L, 0, 101));
    }

    @Test
    @SuppressWarnings("unchecked")
    void findByGameIdUsesDescendingCreatedAtAndIdSort() {
        Review r1 = new Review();
        r1.setId(2L);
        r1.setGame(game);
        r1.setAuthor("Bruno");
        r1.setRating(5);
        r1.setCreatedAt(Instant.now());

        when(gameRepository.existsById(1L)).thenReturn(true);
        when(reviewRepository.findByGameId(eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(r1)));
        when(assembler.toModel(any(Page.class), any(Link.class)))
                .thenReturn(PagedModel.empty());

        service.findByGameId(1L, 0, 10);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(reviewRepository).findByGameId(eq(1L), captor.capture());
        Pageable used = captor.getValue();
        assertEquals(Sort.Direction.DESC, used.getSort().getOrderFor("createdAt").getDirection());
        assertEquals(Sort.Direction.DESC, used.getSort().getOrderFor("id").getDirection());
    }
}
