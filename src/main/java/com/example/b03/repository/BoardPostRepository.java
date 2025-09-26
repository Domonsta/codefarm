package com.example.b03.repository;

import com.example.b03.domain.BoardPost;
import com.example.b03.repository.search.BoardSearchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;

import java.util.List;

public interface BoardPostRepository extends JpaRepository<BoardPost, Integer>, BoardSearchRepository, QuerydslPredicateExecutor<BoardPost> {

    // 공지글 전체 가져오기 (정렬 포함)
    List<BoardPost> findAllByNoticeTrue(Sort sort);

    // 공지글 제외하고 페이징 처리
    Page<BoardPost> findAllByNoticeFalse(Pageable pageable);

    // JpaRepository 기본 CRUD와 페이징 기능 제공
    // BoardSearchRepository는 직접 정의할 검색 메소드를 포함
    // QuerydslPredicateExecutor는 Querydsl Predicate를 받아 동적 쿼리 실행을 지원

}
