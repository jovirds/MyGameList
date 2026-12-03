package br.com.jovirds.data.dto.V2;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.hateoas.RepresentationModel;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

@JsonPropertyOrder({
        "id",
        "name",
        "description",
        "gamesCount",
        "games"
})
public class CollectionResponseDTO extends RepresentationModel<CollectionResponseDTO> implements Serializable {

    private Long id;
    private String name;
    private String description;
    private Integer gamesCount;
    private List<GameDTOV2> games;

    public CollectionResponseDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getGamesCount() { return gamesCount; }
    public void setGamesCount(Integer gamesCount) { this.gamesCount = gamesCount; }

    public List<GameDTOV2> getGames() { return games; }
    public void setGames(List<GameDTOV2> games) { this.games = games; }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        CollectionResponseDTO that = (CollectionResponseDTO) o;
        return Objects.equals(id, that.id) && Objects.equals(name, that.name)
                && Objects.equals(description, that.description)
                && Objects.equals(gamesCount, that.gamesCount)
                && Objects.equals(games, that.games);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), id, name, description, gamesCount, games);
    }
}
