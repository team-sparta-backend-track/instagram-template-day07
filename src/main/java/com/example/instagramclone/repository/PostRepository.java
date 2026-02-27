package com.example.instagramclone.repository;

import com.example.instagramclone.domain.post.entity.Post;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PostRepository extends JpaRepository<Post, Long> {

    // [과제 1 예시답안] 컬렉션 페치 조인과 페이징 동시 사용 시 경고 문제 해결
    // - ToOne 관계인 writer만 Fetch Join으로 쿼리를 최소화. (데이터 뻥튀기 없음)
    // - ToMany 관계인 images는 application.yml의 default_batch_fetch_size(100)를 통해 IN 쿼리로 퍼포먼스 최적화 및 경고 제거.
    @Query("""
        SELECT p FROM Post p
        JOIN FETCH p.writer
        """)
    Slice<Post> findAllWithImages(Pageable pageable);
}