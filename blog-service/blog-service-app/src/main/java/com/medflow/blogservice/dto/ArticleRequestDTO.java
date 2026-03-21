package com.medflow.blogservice.dto;

import com.medflow.blogservice.entity.enums.ArticleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ArticleRequestDTO {

    @NotNull(message = "Author ID must not be null")
    private Long authorId;

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title cannot exceed 255 characters")
    private String title;

    @NotBlank(message = "Content is required")
    @Size(min = 10, max = 10000, message = "Content must be between 10 and 10000 characters")
    private String content;

    private String tags;

    @NotNull(message = "Status is required")
    private ArticleStatus status;
}
