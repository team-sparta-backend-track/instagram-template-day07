package com.example.instagramclone.domain.post.dto.response;

import com.example.instagramclone.domain.post.entity.Post;
import com.example.instagramclone.domain.post.entity.PostImage;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;

// 1. 전체 피드 응답 DTO
public record PostResponse(
        @JsonProperty("feed_id")
        Long id,
        String content,
        String username,
        String profileImageUrl,
        List<PostImageResponse> images, // 자식 엔티티도 반드시 DTO로 변환해야 함!
        LocalDateTime createdAt,
        LikeStatusResponse likeStatus,
        int commentCount
) {
    // Entity -> DTO 변환 정적 팩토리 메서드
    public static PostResponse of(Post post, List<PostImage> postImages) {
        return new PostResponse(
                post.getId(),
                post.getContent(),
                post.getWriter().getUsername(),
                post.getWriter().getProfileImageUrl(),
                // 자식인 PostImage 리스트도 잊지 말고 PostImageResponse DTO로 싹 다 갈아입힙니다.
                postImages.stream()
                        .map(PostImageResponse::from)
                        .toList(),
                post.getCreatedAt(),
                LikeStatusResponse.empty(), // 좋아요 기능은 추후 구현 예정
                0                           // 댓글 기능은 추후 구현 예정
        );
    }
}