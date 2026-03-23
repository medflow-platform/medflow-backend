package com.medflow.blogservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentDTO {

    private Long id;

    @NotNull(message = "Article ID must not be null")
    private Long articleId;

    @NotNull(message = "Commenter ID must not be null")
    private Long commenterId;

    @NotBlank(message = "Content is required")
    private String content;

    private LocalDateTime createdAt;
}
