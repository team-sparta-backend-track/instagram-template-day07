package com.example.instagramclone.domain.post.dto.response;

import com.example.instagramclone.domain.post.entity.PostImage;
import com.fasterxml.jackson.annotation.JsonProperty;

// 2. 피드 이미지 응답 DTO
public record PostImageResponse(
        @JsonProperty("image_id")
        Long id,
        String imageUrl,
        Integer imageOrder
) {
    public static PostImageResponse from(PostImage postImage) {
        return new PostImageResponse(
                postImage.getId(),
                postImage.getImageUrl(),
                postImage.getImgOrder()
        );
    }
}