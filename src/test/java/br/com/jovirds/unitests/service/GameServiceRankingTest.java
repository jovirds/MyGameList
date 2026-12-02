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
    void getDeveloperRankingRejectsInvalidParameters() {
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(1, -1, 12));
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(1, 0, 0));
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(1, 0, 101));
        assertThrows(BadRequestException.class, () -> service.getDeveloperRanking(0, 0, 12));
        verifyNoInteractions(repository);
    }
}
