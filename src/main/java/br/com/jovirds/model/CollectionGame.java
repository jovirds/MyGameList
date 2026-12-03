package br.com.jovirds.model;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "collection_games")
public class CollectionGame implements Serializable {

    @EmbeddedId
    private CollectionGameId id = new CollectionGameId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("collectionId")
    @JoinColumn(name = "collection_id", nullable = false)
    private GameCollection collection;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("gameId")
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    @Column(name = "added_at", nullable = false)
    private Instant addedAt;

    public CollectionGame() {}

    public CollectionGame(GameCollection collection, Game game, Instant addedAt) {
        this.collection = collection;
        this.game = game;
        this.addedAt = addedAt;
        this.id = new CollectionGameId(collection.getId(), game.getId());
    }

    public CollectionGameId getId() { return id; }
    public void setId(CollectionGameId id) { this.id = id; }

    public GameCollection getCollection() { return collection; }
    public void setCollection(GameCollection collection) { this.collection = collection; }

    public Game getGame() { return game; }
    public void setGame(Game game) { this.game = game; }

    public Instant getAddedAt() { return addedAt; }
    public void setAddedAt(Instant addedAt) { this.addedAt = addedAt; }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        CollectionGame that = (CollectionGame) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
