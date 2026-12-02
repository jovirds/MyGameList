package br.com.jovirds.data.dto.V2;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.Relation;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@JsonPropertyOrder({
        "id",
        "author",
        "rating",
        "comment",
        "created_at"
})
@Relation(collectionRelation = "reviews")
public class ReviewResponseDTO extends RepresentationModel<ReviewResponseDTO> implements Serializable {

    private Long id;
    private String author;
    private Integer rating;
    private String comment;

    @JsonProperty("created_at")
    private Instant createdAt;

    public ReviewResponseDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        ReviewResponseDTO that = (ReviewResponseDTO) o;
        return Objects.equals(id, that.id) && Objects.equals(author, that.author) && Objects.equals(rating, that.rating) && Objects.equals(comment, that.comment) && Objects.equals(createdAt, that.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), id, author, rating, comment, createdAt);
    }
}
