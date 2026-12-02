package br.com.jovirds.service;

import br.com.jovirds.controllers.GameControllerV2;
import br.com.jovirds.data.dto.V2.ReviewRequestDTO;
import br.com.jovirds.data.dto.V2.ReviewResponseDTO;
import br.com.jovirds.exception.BadRequestException;
import br.com.jovirds.exception.ConflictException;
import br.com.jovirds.exception.ResourceNotFoundException;
import br.com.jovirds.model.Game;
import br.com.jovirds.model.Review;
import br.com.jovirds.repository.GameRepository;
import br.com.jovirds.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Service
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private PagedResourcesAssembler<ReviewResponseDTO> assembler;

    @Transactional
    public ReviewResponseDTO createReview(Long gameId, ReviewRequestDTO request) {
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new ResourceNotFoundException("No records found for this ID"));

        if (reviewRepository.existsByGameIdAndAuthorIgnoreCase(gameId, request.getAuthor())) {
            throw new ConflictException("Author has already reviewed this game");
        }

        Review review = new Review();
        review.setGame(game);
        review.setAuthor(request.getAuthor());
        review.setRating(request.getRating());
        review.setComment(request.getComment());
        review.setCreatedAt(Instant.now());

        ReviewResponseDTO dto = toDTO(reviewRepository.save(review));
        addHateoasLinks(dto, gameId);
        return dto;
    }

    @Transactional(readOnly = true)
    public PagedModel<EntityModel<ReviewResponseDTO>> findByGameId(Long gameId, Integer page, Integer size) {
        if (page == null || page < 0 || size == null || size < 1 || size > 100) {
            throw new BadRequestException("Invalid pagination parameters: page must be >= 0 and size must be between 1 and 100");
        }

        if (!gameRepository.existsById(gameId)) {
            throw new ResourceNotFoundException("No records found for this ID");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        Page<ReviewResponseDTO> reviewPage = reviewRepository.findByGameId(gameId, pageable)
                .map(review -> {
                    ReviewResponseDTO dto = toDTO(review);
                    addHateoasLinks(dto, gameId);
                    return dto;
                });

        Link selfLink = linkTo(methodOn(GameControllerV2.class)
                .findReviewsByGameId(gameId, page, size))
                .withSelfRel();

        return assembler.toModel(reviewPage, selfLink);
    }

    private ReviewResponseDTO toDTO(Review review) {
        ReviewResponseDTO dto = new ReviewResponseDTO();
        dto.setId(review.getId());
        dto.setAuthor(review.getAuthor());
        dto.setRating(review.getRating());
        dto.setComment(review.getComment());
        dto.setCreatedAt(review.getCreatedAt());
        return dto;
    }

    private void addHateoasLinks(ReviewResponseDTO dto, Long gameId) {
        dto.add(linkTo(GameControllerV2.class).slash(gameId).slash("reviews").slash(dto.getId()).withSelfRel().withType("GET"));
        dto.add(linkTo(methodOn(GameControllerV2.class).findByIdV2(gameId)).withRel("game").withType("GET"));
    }
}
