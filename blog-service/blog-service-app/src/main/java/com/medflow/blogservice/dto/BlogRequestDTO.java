package com.medflow.blogservice.dto;

import com.medflow.blogservice.entity.enums.BlogStatus;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BlogRequestDTO {
    private String title;
    private String content;
    private String summary;
    private String authorId;
    private String authorName;
    private String category;
    private String coverImageUrl;
    private BlogStatus status;
}
