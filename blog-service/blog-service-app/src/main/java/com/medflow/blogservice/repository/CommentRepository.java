package com.medflow.blogservice.repository;

import com.medflow.blogservice.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByArticle_IdOrderByCreatedAtDesc(Long articleId);
}
