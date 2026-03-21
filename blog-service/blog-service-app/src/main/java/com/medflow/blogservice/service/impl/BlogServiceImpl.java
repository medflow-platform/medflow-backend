package com.medflow.blogservice.service.impl;

import com.medflow.blogservice.dto.ArticleRequestDTO;
import com.medflow.blogservice.dto.ArticleResponseDTO;
import com.medflow.blogservice.dto.CommentDTO;
import com.medflow.blogservice.entity.Article;
import com.medflow.blogservice.entity.Comment;
import com.medflow.blogservice.entity.enums.ArticleStatus;
import com.medflow.blogservice.exception.ResourceNotFoundException;
import com.medflow.blogservice.repository.ArticleRepository;
import com.medflow.blogservice.repository.CommentRepository;
import com.medflow.blogservice.service.BlogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BlogServiceImpl implements BlogService {

    private final ArticleRepository articleRepository;
    private final CommentRepository commentRepository;

    @Override
    @Transactional
    public ArticleResponseDTO createArticle(ArticleRequestDTO requestDTO) {
        Article article = Article.builder()
                .authorId(requestDTO.getAuthorId())
                .title(requestDTO.getTitle())
                .content(requestDTO.getContent())
                .tags(requestDTO.getTags())
                .status(requestDTO.getStatus())
                .build();
                
        if (requestDTO.getStatus() == ArticleStatus.PUBLISHED) {
            article.setPublishedDate(LocalDateTime.now());
        }
        
        return mapArticleToDTO(articleRepository.save(article));
    }

    @Override
    @Transactional
    public ArticleResponseDTO updateArticle(Long id, ArticleRequestDTO requestDTO) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found with id: " + id));
                
        article.setTitle(requestDTO.getTitle());
        article.setContent(requestDTO.getContent());
        article.setTags(requestDTO.getTags());
        
        if (article.getStatus() != ArticleStatus.PUBLISHED && requestDTO.getStatus() == ArticleStatus.PUBLISHED) {
            article.setPublishedDate(LocalDateTime.now());
        }
        article.setStatus(requestDTO.getStatus());
        
        return mapArticleToDTO(articleRepository.save(article));
    }

    @Override
    public ArticleResponseDTO getArticleById(Long id) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found with id: " + id));
        return mapArticleToDTO(article);
    }

    @Override
    public List<ArticleResponseDTO> getPublishedArticles() {
        return articleRepository.findByStatusOrderByPublishedDateDesc(ArticleStatus.PUBLISHED).stream()
                .map(this::mapArticleToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<ArticleResponseDTO> getArticlesByAuthorId(Long authorId) {
        return articleRepository.findByAuthorId(authorId).stream()
                .map(this::mapArticleToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CommentDTO addComment(CommentDTO dto) {
        Article article = articleRepository.findById(dto.getArticleId())
                .orElseThrow(() -> new ResourceNotFoundException("Article not found with id: " + dto.getArticleId()));
                
        Comment comment = Comment.builder()
                .article(article)
                .commenterId(dto.getCommenterId())
                .content(dto.getContent())
                .build();
                
        return mapCommentToDTO(commentRepository.save(comment));
    }

    @Override
    public List<CommentDTO> getCommentsByArticleId(Long articleId) {
        return commentRepository.findByArticle_IdOrderByCreatedAtDesc(articleId).stream()
                .map(this::mapCommentToDTO)
                .collect(Collectors.toList());
    }

    private ArticleResponseDTO mapArticleToDTO(Article a) {
        ArticleResponseDTO dto = new ArticleResponseDTO();
        dto.setId(a.getId());
        dto.setAuthorId(a.getAuthorId());
        dto.setTitle(a.getTitle());
        dto.setContent(a.getContent());
        dto.setTags(a.getTags());
        dto.setStatus(a.getStatus());
        dto.setPublishedDate(a.getPublishedDate());
        dto.setCreatedAt(a.getCreatedAt());
        dto.setUpdatedAt(a.getUpdatedAt());
        return dto;
    }

    private CommentDTO mapCommentToDTO(Comment c) {
        CommentDTO dto = new CommentDTO();
        dto.setId(c.getId());
        dto.setArticleId(c.getArticle().getId());
        dto.setCommenterId(c.getCommenterId());
        dto.setContent(c.getContent());
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }
}
