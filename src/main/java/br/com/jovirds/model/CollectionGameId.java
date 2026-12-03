package br.com.jovirds.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class CollectionGameId implements Serializable {

    @Column(name = "collection_id")
    private Long collectionId;

    @Column(name = "game_id")
    private Long gameId;

    public CollectionGameId() {}

    public CollectionGameId(Long collectionId, Long gameId) {
        this.collectionId = collectionId;
        this.gameId = gameId;
    }

    public Long getCollectionId() { return collectionId; }
    public void setCollectionId(Long collectionId) { this.collectionId = collectionId; }

    public Long getGameId() { return gameId; }
    public void setGameId(Long gameId) { this.gameId = gameId; }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        CollectionGameId that = (CollectionGameId) o;
        return Objects.equals(collectionId, that.collectionId) && Objects.equals(gameId, that.gameId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(collectionId, gameId);
    }
}
