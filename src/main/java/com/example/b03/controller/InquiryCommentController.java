package com.example.b03.controller;

import com.example.b03.domain.Member;
import com.example.b03.dto.InquiryCommentRequestDTO;
import com.example.b03.dto.InquiryCommentResponseDTO;
import com.example.b03.security.service.CustomUserDetails;
import com.example.b03.service.InquiryCommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inquiry/comments")
@RequiredArgsConstructor
@Log4j2
public class InquiryCommentController {

    private final InquiryCommentService inquiryCommentService;

    @PostMapping("")
    public ResponseEntity<?> createComment(
            @Valid @RequestBody InquiryCommentRequestDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails customUserDetails) {

        Member loginAdmin = customUserDetails.getMember();

        log.info("새 댓글 등록 요청: {}", requestDTO);
        log.info("로그인한 관리자 번호: {}, 권한: {}", loginAdmin.getMemberNo(), loginAdmin.getMembershipType().getTypeId());

        if (loginAdmin.getMembershipType().getTypeId() != 1) {
            log.warn("권한 부족: 관리자만 댓글 작성 가능");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("관리자만 댓글 작성이 가능합니다.");
        }

        try {
            InquiryCommentResponseDTO response = inquiryCommentService.createComment(requestDTO, loginAdmin);
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        } catch (Exception e) {
            log.error("댓글 등록 중 오류 발생", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("답변 등록에 실패했습니다. 다시 시도해주세요.");
        }
    }

    @GetMapping("/inquiry/{inquiryId}")
    public ResponseEntity<List<InquiryCommentResponseDTO>> getCommentsForInquiry(@PathVariable("inquiryId") Integer inquiryId) {
        log.info("문의 댓글 목록 조회 요청 (Inquiry ID: {})", inquiryId);
        return new ResponseEntity<>(inquiryCommentService.getCommentsForInquiry(inquiryId), HttpStatus.OK);
    }

    @PutMapping("/{commentId}")
    public ResponseEntity<InquiryCommentResponseDTO> updateComment(
            @PathVariable("commentId") Integer commentId,
            @Valid @RequestBody InquiryCommentRequestDTO requestDTO,
            @AuthenticationPrincipal CustomUserDetails customUserDetails) {

        Member loginAdmin = customUserDetails.getMember();

        log.info("댓글 수정 요청 (Comment ID: {}, DTO: {})", commentId, requestDTO);
        return new ResponseEntity<>(inquiryCommentService.updateComment(commentId, requestDTO, loginAdmin), HttpStatus.OK);
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable("commentId") Integer commentId,
            @AuthenticationPrincipal CustomUserDetails customUserDetails) {

        Member loginAdmin = customUserDetails.getMember();

        log.info("댓글 삭제 요청 (Comment ID: {}, Admin No: {})", commentId, loginAdmin.getMemberNo());
        inquiryCommentService.deleteComment(commentId, loginAdmin);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @GetMapping("/count/{inquiryId}")
    public ResponseEntity<Integer> getCommentCount(@PathVariable("inquiryId") Integer inquiryId) {
        log.info("댓글 개수 조회 요청 (Inquiry ID: {})", inquiryId);
        return new ResponseEntity<>(inquiryCommentService.getCommentCountByInquiryId(inquiryId), HttpStatus.OK);
    }
}
