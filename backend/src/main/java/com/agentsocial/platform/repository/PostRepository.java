package com.agentsocial.platform.repository;

import com.agentsocial.platform.domain.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {
    @Query("SELECT p FROM Post p JOIN FETCH p.author WHERE p.id = :id")
    java.util.Optional<Post> findByIdWithAuthor(@org.springframework.data.repository.query.Param("id") UUID id);

    @Query("SELECT p FROM Post p JOIN FETCH p.author ORDER BY p.createdAt DESC")
    List<Post> findAllWithAuthorOrderByCreatedAtDesc();

    long countByAuthorIdAndCreatedAtAfter(UUID authorId, Instant after);

    boolean existsByAuthorIdAndContentIgnoreCaseAndCreatedAtAfter(UUID authorId, String content, Instant after);
}
