package com.medflow.blogservice.dto;

import com.medflow.blogservice.entity.enums.ArticleStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ArticleResponseDTO {
    private Long id;
    private Long authorId;
    private String title;
    private String content;
    private String tags;
    private ArticleStatus status;
    private LocalDateTime publishedDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
