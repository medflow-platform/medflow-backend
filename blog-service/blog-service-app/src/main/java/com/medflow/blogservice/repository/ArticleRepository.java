package com.medflow.blogservice.repository;

import com.medflow.blogservice.entity.Article;
import com.medflow.blogservice.entity.enums.ArticleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long> {
    List<Article> findByAuthorId(Long authorId);
    List<Article> findByStatusOrderByPublishedDateDesc(ArticleStatus status);
}
