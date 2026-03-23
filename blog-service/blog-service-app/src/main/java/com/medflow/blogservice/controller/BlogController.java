package com.medflow.blogservice.controller;

import com.medflow.blogservice.dto.ArticleRequestDTO;
import com.medflow.blogservice.dto.ArticleResponseDTO;
import com.medflow.blogservice.dto.CommentDTO;
import com.medflow.blogservice.service.BlogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/blog")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    // Articles
    @PostMapping("/articles")
    public ResponseEntity<ArticleResponseDTO> createArticle(@Valid @RequestBody ArticleRequestDTO requestDTO) {
        return new ResponseEntity<>(blogService.createArticle(requestDTO), HttpStatus.CREATED);
    }

    @PutMapping("/articles/{id}")
    public ResponseEntity<ArticleResponseDTO> updateArticle(
            @PathVariable Long id, @Valid @RequestBody ArticleRequestDTO requestDTO) {
        return ResponseEntity.ok(blogService.updateArticle(id, requestDTO));
    }

    @GetMapping("/articles/{id}")
    public ResponseEntity<ArticleResponseDTO> getArticleById(@PathVariable Long id) {
        return ResponseEntity.ok(blogService.getArticleById(id));
    }

    @GetMapping("/articles")
    public ResponseEntity<List<ArticleResponseDTO>> getPublishedArticles() {
        return ResponseEntity.ok(blogService.getPublishedArticles());
    }

    @GetMapping("/articles/author/{authorId}")
    public ResponseEntity<List<ArticleResponseDTO>> getArticlesByAuthorId(@PathVariable Long authorId) {
        return ResponseEntity.ok(blogService.getArticlesByAuthorId(authorId));
    }

    // Comments
    @PostMapping("/comments")
    public ResponseEntity<CommentDTO> addComment(@Valid @RequestBody CommentDTO commentDTO) {
        return new ResponseEntity<>(blogService.addComment(commentDTO), HttpStatus.CREATED);
    }

    @GetMapping("/articles/{articleId}/comments")
    public ResponseEntity<List<CommentDTO>> getCommentsByArticleId(@PathVariable Long articleId) {
        return ResponseEntity.ok(blogService.getCommentsByArticleId(articleId));
    }
}
