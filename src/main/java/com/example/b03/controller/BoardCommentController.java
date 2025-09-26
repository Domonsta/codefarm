package com.example.b03.controller;

import com.example.b03.dto.BoardCommentDTO;
import com.example.b03.dto.BoardPageRequestDTO;
import com.example.b03.dto.BoardPageResponseDTO;
import com.example.b03.dto.MemberDTO;
import com.example.b03.security.service.CustomUserDetails;
import com.example.b03.service.BoardCommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/board/comments")
@Log4j2
@RequiredArgsConstructor
public class BoardCommentController {

    private final BoardCommentService boardCommentService;

    // 로그인한 사용자 정보 가져오는 메서드
    private MemberDTO getLoginMemberDTO() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails)) {
            return null;
        }
        return ((CustomUserDetails) authentication.getPrincipal()).getMemberDTO();
    }

    // 댓글 등록 (Ajax)
    @PostMapping("")
    public ResponseEntity<?> register(@RequestBody @Valid BoardCommentDTO dto) {
        MemberDTO loginMemberDTO = getLoginMemberDTO();
        if (loginMemberDTO == null) {
            return ResponseEntity.status(401).body("로그인이 필요합니다.");
        }

        Integer commentId = boardCommentService.registerComment(dto, loginMemberDTO);
        return ResponseEntity.ok(commentId);
    }

    // 댓글 수정 (Ajax)
    @PutMapping("/{commentId}")
    public ResponseEntity<?> update(@PathVariable Integer commentId,
                                    @RequestBody @Valid BoardCommentDTO dto) {
        MemberDTO loginMemberDTO = getLoginMemberDTO();
        if (loginMemberDTO == null) {
            return ResponseEntity.status(401).body("로그인이 필요합니다.");
        }

        boardCommentService.updateComment(commentId, dto, loginMemberDTO);
        return ResponseEntity.ok("댓글이 수정되었습니다.");
    }

    // 댓글 삭제 (Ajax)
    @DeleteMapping("/{commentId}")
    public ResponseEntity<?> delete(@PathVariable Integer commentId) {
        MemberDTO loginMemberDTO = getLoginMemberDTO();
        if (loginMemberDTO == null) {
            return ResponseEntity.status(401).body("로그인이 필요합니다.");
        }

        boardCommentService.deleteComment(commentId, loginMemberDTO);
        return ResponseEntity.ok("댓글이 삭제되었습니다.");
    }

    // 댓글 목록 조회
    @GetMapping("/post/{postId}")
    public ResponseEntity<BoardPageResponseDTO<BoardCommentDTO>> getList(@PathVariable Integer postId,
                                                                         @ModelAttribute BoardPageRequestDTO requestDTO) {
        BoardPageResponseDTO<BoardCommentDTO> responseDTO = boardCommentService.getListCommentsOfBoard(postId, requestDTO);
        return ResponseEntity.ok(responseDTO);
    }
}
