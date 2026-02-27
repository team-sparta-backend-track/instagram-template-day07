package com.example.instagramclone.service;

import com.example.instagramclone.domain.common.dto.FeedResponse;
import com.example.instagramclone.domain.post.dto.request.PostCreateRequest;
import com.example.instagramclone.domain.post.dto.response.PostResponse;
import com.example.instagramclone.domain.post.entity.Post;
import com.example.instagramclone.domain.post.entity.PostImage;
import com.example.instagramclone.repository.PostRepository;
import com.example.instagramclone.service.MemberService;
import com.example.instagramclone.util.FileStore;
import com.example.instagramclone.domain.member.entity.Member;
import com.example.instagramclone.exception.MemberErrorCode;
import com.example.instagramclone.exception.MemberException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final MemberService memberService;
    private final FileStore fileStore;

    @Transactional
    public void create(PostCreateRequest request, List<MultipartFile> images, Long loginMemberId) {
        if (loginMemberId == null) {
            throw new MemberException(MemberErrorCode.UNAUTHORIZED_ACCESS);
        }

        Member writer = memberService.getMemberById(loginMemberId);

        Post post = Post.builder()
                .content(request.content())
                .writer(writer)
                .build();


        if (images != null && !images.isEmpty()) {
            IntStream.range(0, images.size())
                    .forEach(i -> {
                        try {
                            String imageUrl = fileStore.storeFile(images.get(i));

                            PostImage postImage = PostImage.builder()
                                    .post(post)
                                    .imageUrl(imageUrl)
                                    .imgOrder(i + 1)
                                    .build();

                            // 양방향 연관관계 설정 (여기에 담아두기만 하면!)
                            post.addImage(postImage);

                        } catch (IOException e) {
                            throw new RuntimeException("피드 이미지 저장 중 오류가 발생했습니다.", e);
                        }
                    });
        }

        // Post만 저장해도, CascadeType.ALL 덕분에 리스트에 담긴 PostImage들이 자동으로 INSERT 됩니다!
        postRepository.save(post);

    }

    // [Day 7] 반환 타입을 List<Post> 에서 FeedResponse<PostResponse> 로 변경
    public FeedResponse<PostResponse> getFeed(Pageable pageable) {
        // 1. 데이터베이스에서 게시물(엔티티)을 모두 조회
        Slice<Post> posts = postRepository.findAllWithImages(pageable);


        // 2. 응답을 엔티티에서 DTO(PostResponse)로 일괄 변환 (마네킹에 옷 입히기)
        List<PostResponse> feedList = posts.getContent().stream()
                .map(PostResponse::from) // Post 객체가 하나씩 들어가서 PostResponse로 튀어나옴
                .toList();

        // 3. 임시로 hasNext는 false 고정 (페이징은 다음 스텝에서 적용합니다!)
        return FeedResponse.of(posts.hasNext(), feedList);
    }
}