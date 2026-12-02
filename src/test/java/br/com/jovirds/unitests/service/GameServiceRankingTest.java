package br.com.jovirds.unitests.service;

import br.com.jovirds.data.dto.V2.DeveloperRankingDTO;
import br.com.jovirds.exception.BadRequestException;
import br.com.jovirds.repository.GameRepository;
import br.com.jovirds.repository.projection.DeveloperRankingProjection;
import br.com.jovirds.service.GameService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameServiceRankingTest {

    @InjectMocks
    private GameService service;

    @Mock
    private GameRepository repository;

    @Mock
    private PagedResourcesAssembler<DeveloperRankingDTO> rankingAssembler;

    @Test
    void getDeveloperRankingRoundsAverageHalfUpToOneDecimal() {
        DeveloperRankingProjection projection = new DeveloperRankingProjection() {
            @Override
            public String getDeveloper() {
                return "Nintendo";
            }

            @Override
            public Long getGamesCount() {
                return 3L;
            }

            @Override
            public Double getAverageRating() {
                return (4.0 + 5.0 + 5.0) / 3.0;
            }
        };

        Page<DeveloperRankingProjection> page = new PageImpl<>(
                List.of(projection),
                PageRequest.of(0, 12),
                1
        );
        when(repository.findDeveloperRanking(eq(1), any())).thenReturn(page);

        PagedModel<EntityModel<DeveloperRankingDTO>> expected = PagedModel.empty();
        when(rankingAssembler.toModel(any(Page.class), any(Link.class))).thenReturn(expected);

        PagedModel<EntityModel<DeveloperRankingDTO>> result = service.getDeveloperRanking(1, 0, 12);

        assertSame(expected, result);

        ArgumentCaptor<Page<DeveloperRankingDTO>> pageCaptor = ArgumentCaptor.forClass(Page.class);
        ArgumentCaptor<Link> linkCaptor = ArgumentCaptor.forClass(Link.class);
        verify(rankingAssembler).toModel(pageCaptor.capture(), linkCaptor.capture());

        DeveloperRankingDTO dto = pageCaptor.getValue().getContent().get(0);
        assertEquals("Nintendo", dto.getDeveloper());
        assertEquals(3L, dto.getGamesCount());
        assertEquals(4.7, dto.getAverageRating());

        String href = linkCaptor.getValue().getHref();
        assertTrue(href.contains("/api/game/v2/ranking"));
        assertTrue(href.contains("minGames=1"));
        assertTrue(href.contains("page=0"));
        assertTrue(href.contains("size=12"));
    }

    @Test
    void getDeveloperRankingRejectsInvalidParameters() {
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(1, -1, 12));
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(1, 0, 0));
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(1, 0, 101));
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(0, 0, 12));
        verifyNoInteractions(repository);
    }
}
