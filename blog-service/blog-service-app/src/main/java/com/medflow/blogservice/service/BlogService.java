package com.medflow.blogservice.service;

import com.medflow.blogservice.dto.ArticleRequestDTO;
import com.medflow.blogservice.dto.ArticleResponseDTO;
import com.medflow.blogservice.dto.CommentDTO;

import java.util.List;

public interface BlogService {
    ArticleResponseDTO createArticle(ArticleRequestDTO requestDTO);
    ArticleResponseDTO updateArticle(Long id, ArticleRequestDTO requestDTO);
    ArticleResponseDTO getArticleById(Long id);
    List<ArticleResponseDTO> getPublishedArticles();
    List<ArticleResponseDTO> getArticlesByAuthorId(Long authorId);
    
    CommentDTO addComment(CommentDTO commentDTO);
    List<CommentDTO> getCommentsByArticleId(Long articleId);
}
