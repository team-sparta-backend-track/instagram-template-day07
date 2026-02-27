package com.example.instagramclone.domain.post.dto.response;

// 3. 좋아요 상태 응답 DTO (현재는 연습용 고정값)
public record LikeStatusResponse(
        boolean liked,
        int likeCount
) {
    public static LikeStatusResponse empty() {
        return new LikeStatusResponse(false, 0);
    }
}