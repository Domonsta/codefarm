package com.example.b03.repository;

import com.example.b03.domain.Inquiry;
import com.example.b03.domain.InquiryComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;

import java.util.List;

public interface InquiryCommentRepository extends JpaRepository<InquiryComment, Integer>, QuerydslPredicateExecutor<InquiryComment> {

    // 특정 Inquiry 객체에 연결된 댓글 목록을 조회 (isDeleted가 false이고 createdAt 오름차순)
    // InquiryCommentServiceImpl의 getCommentsForInquiry() 메서드에서 사용
    List<InquiryComment> findByInquiryAndIsDeletedFalseOrderByCreatedAtAsc(Inquiry inquiry);

    //  특정 Inquiry에 대한 삭제되지 않은 댓글의 개수를 세는 메서드
    // InquiryCommentServiceImpl의 getCommentCountByInquiryId() 메서드에서 사용
    int countByInquiryAndIsDeletedFalse(Inquiry inquiry);

}