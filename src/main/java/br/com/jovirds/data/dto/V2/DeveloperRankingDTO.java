package br.com.jovirds.data.dto.V2;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.io.Serializable;
import java.util.Objects;

@JsonPropertyOrder({
        "developer",
        "gamesCount",
        "averageRating"
})
@Relation(collectionRelation = "developers")
public class DeveloperRankingDTO extends RepresentationModel<DeveloperRankingDTO> implements Serializable {

    private String developer;
    private Long gamesCount;
    private Double averageRating;

    public DeveloperRankingDTO() {
    }

    public DeveloperRankingDTO(String developer, Long gamesCount, Double averageRating) {
        this.developer = developer;
        this.gamesCount = gamesCount;
        this.averageRating = averageRating;
    }

    public String getDeveloper() {
        return developer;
    }

    public void setDeveloper(String developer) {
        this.developer = developer;
    }

    public Long getGamesCount() {
        return gamesCount;
    }

    public void setGamesCount(Long gamesCount) {
        this.gamesCount = gamesCount;
    }

    public Double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(Double averageRating) {
        this.averageRating = averageRating;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        DeveloperRankingDTO that = (DeveloperRankingDTO) o;
        return Objects.equals(developer, that.developer)
                && Objects.equals(gamesCount, that.gamesCount)
                && Objects.equals(averageRating, that.averageRating);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), developer, gamesCount, averageRating);
    }
}
