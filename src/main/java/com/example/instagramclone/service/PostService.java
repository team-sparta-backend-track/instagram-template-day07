package com.example.instagramclone.service;

import com.example.instagramclone.domain.common.dto.FeedResponse;
import com.example.instagramclone.domain.member.entity.Member;
import com.example.instagramclone.domain.post.dto.request.PostCreateRequest;
import com.example.instagramclone.domain.post.dto.response.PostResponse;
import com.example.instagramclone.domain.post.entity.Post;
import com.example.instagramclone.domain.post.entity.PostImage;
import com.example.instagramclone.exception.MemberErrorCode;
import com.example.instagramclone.exception.MemberException;
import com.example.instagramclone.repository.PostImageRepository;
import com.example.instagramclone.repository.PostRepository;
import com.example.instagramclone.util.FileStore;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final PostImageRepository postImageRepository;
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

        // 1. [과제 2 예시답안] 단방향 연관관계이므로 필드를 통한 Cascade를 쓸 수 없습니다. 먼저 부모 엔티티(Post)를 저장합니다.
        Post savedPost = postRepository.save(post);

        // 2. 업로드된 이미지 파일들을 FileStore를 통해 저장하고 PostImage 엔티티 생성
        if (images != null && !images.isEmpty()) {
            List<PostImage> postImages = IntStream.range(0, images.size())
                    .mapToObj(i -> {
                        try {
                            String imageUrl = fileStore.storeFile(images.get(i));
                            return PostImage.builder()
                                    .post(savedPost) // 단방향이므로 연관관계의 주인인 PostImage에서 직접 Post를 세팅!
                                    .imageUrl(imageUrl)
                                    .imgOrder(i + 1)
                                    .build();
                        } catch (IOException e) {
                            throw new RuntimeException("피드 이미지 저장 중 오류가 발생했습니다.", e);
                        }
                    })
                    .toList();

            // 3. [과제 2 예시답안] 자식 엔티티들을 명시적으로 Batch Save 합니다.
            postImageRepository.saveAll(postImages);
        }

    }

    // 반환 타입을 FeedResponse<PostResponse> 로 변경
    public FeedResponse<PostResponse> getFeed(Pageable pageable) {
        // 1. [과제 2 예시답안] 단방향 조회 전략: 부모(Post)만 페이징 조회합니다. (데이터 뻥튀기 0%, 완벽하게 안전한 페이징!)
        Slice<Post> postSlice = postRepository.findAllWithImages(pageable);
        List<Post> posts = postSlice.getContent();

        // 엣지 케이스 방어: 조회된 게시물이 없으면 빈 리스트로 즉시 반환하여 불필요한 IN 쿼리 방지
        if (posts.isEmpty()) {
            return FeedResponse.of(postSlice.hasNext(), Collections.emptyList());
        }

        // 2. 조회된 부모들을 기반으로 자식 이미지들을 IN 쿼리 한 방으로 전부 가져옵니다.
        List<PostImage> allImages = postImageRepository.findByPostIn(posts);

        // 3. 자식 이미지들을 부모 엔티티(또는 ID)를 기준으로 메모리에서 그룹핑합니다.
        // 결과: Map<부모, List<자기 자식들>> 형태가 됩니다.
        Map<Post, List<PostImage>> imageMap = allImages.stream()
                .collect(Collectors.groupingBy(PostImage::getPost));

        // 4. 응답을 엔티티에서 DTO(PostResponse)로 변환 (그룹핑된 이미지를 수동으로 조립 및 정렬)
        List<PostResponse> feedList = posts.stream()
                .map(post -> {
                    // Map에서 자기 자식들을 꺼내오고, 없다면 빈 리스트 반환
                    List<PostImage> postImages = imageMap.getOrDefault(post, Collections.emptyList())
                            .stream()
                            .sorted(Comparator.comparing(PostImage::getImgOrder)) // 순서에 맞게 정렬!
                            .toList();

                    return PostResponse.of(post, postImages);
                })
                .toList();

        // slice.hasNext()를 통해 다음 페이지 여부 전달
        return FeedResponse.of(postSlice.hasNext(), feedList);
    }
}