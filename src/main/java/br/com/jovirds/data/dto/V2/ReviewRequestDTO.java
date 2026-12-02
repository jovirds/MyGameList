package br.com.jovirds.data.dto.V2;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;

import java.io.Serializable;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ReviewRequestDTO implements Serializable {

    @NotBlank(message = "Author is required")
    @Size(min = 2, max = 50, message = "Author must be between 2 and 50 characters")
    @Pattern(regexp = "^\\S(.*\\S)?$", message = "Author must not have leading or trailing spaces")
    private String author;

    @NotNull(message = "Rating is required")
    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must be at most 5")
    private Integer rating;

    @Size(max = 500, message = "Comment must be at most 500 characters")
    private String comment;

    public ReviewRequestDTO() {}

    public ReviewRequestDTO(String author, Integer rating, String comment) {
        this.author = author;
        this.rating = rating;
        this.comment = comment;
    }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
