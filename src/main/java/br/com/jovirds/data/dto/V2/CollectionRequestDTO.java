package br.com.jovirds.data.dto.V2;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CollectionRequestDTO implements Serializable {

    @NotBlank(message = "Name is required")
    @Size(min = 3, max = 60, message = "Name must be between 3 and 60 characters")
    @Pattern(regexp = "^\\S(.*\\S)?$", message = "Name must not have leading or trailing spaces")
    private String name;

    @Size(max = 255, message = "Description must be at most 255 characters")
    private String description;

    public CollectionRequestDTO() {}

    public CollectionRequestDTO(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
