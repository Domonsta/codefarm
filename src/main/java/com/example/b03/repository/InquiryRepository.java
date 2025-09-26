package com.example.b03.repository;

import com.example.b03.domain.Inquiry;
import com.example.b03.repository.search.InquirySearch; // ⭐ InquirySearch import! ⭐
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InquiryRepository extends JpaRepository<Inquiry, Integer>, InquirySearch {

    // 검색 조건(searchType, keyword)이 없을 때 사용될 메서드
    // 삭제되지 않은 문의글을 최신순(inquiryId)으로 정렬하여 페이징 처리
    Page<Inquiry> findByIsDeletedFalseOrderByInquiryIdDesc(Pageable pageable);

    // 특정 회원이 작성한 문의글 목록 조회
    Page<Inquiry> findByMember_MemberNoAndIsDeletedFalseOrderByInquiryIdDesc(Integer memberNo, Pageable pageable);

    // 삭제되지 않은 특정 회원의 문의글인지 확인
    boolean existsByInquiryIdAndMember_MemberNoAndIsDeletedFalse(Integer inquiryId, Integer memberNo);

    @EntityGraph(attributePaths = {"membershipType"})
    @Query("SELECT i FROM Inquiry i JOIN FETCH i.member WHERE i.inquiryId = :inquiryId")
    Optional<Inquiry> findByInquiryIdWithMembershipType(@Param("inquiryId") Integer inquiryId);

}