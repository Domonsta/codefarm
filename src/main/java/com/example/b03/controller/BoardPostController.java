package com.example.b03.controller;

import com.example.b03.dto.*;
import com.example.b03.security.service.CustomUserDetails;
import com.example.b03.service.BoardService;
import com.example.b03.service.BoardCommentService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/boardpost")
@RequiredArgsConstructor
@Log4j2
public class BoardPostController {

    private final BoardService boardService;
    private final BoardCommentService boardCommentService;

    // 로그인한 사용자 정보 MemberDTO를 모든 핸들러 메서드의 모델에 자동 추가
    @ModelAttribute
    public void addMemberDTOToModel(@AuthenticationPrincipal CustomUserDetails customUserDetails, Model model) {
        if (customUserDetails != null) {
            model.addAttribute("memberDTO", customUserDetails.getMemberDTO());
        }
    }

    private boolean isAdmin(MemberDTO memberDTO) {
        return memberDTO != null && memberDTO.getMembershipTypeId() == 1;
    }

    // 게시글 목록
    @GetMapping("/list")
    public String list(BoardPageRequestDTO pageRequestDTO, Model model) {
        log.info("게시글 목록 요청: " + pageRequestDTO);

        BoardPageResponseDTO<BoardPostDTO> responseDTO;

        if (pageRequestDTO.getKeyword() != null && !pageRequestDTO.getKeyword().trim().isEmpty()) {
            responseDTO = boardService.searchAll(pageRequestDTO);
        } else {
            responseDTO = boardService.getList(pageRequestDTO);
        }

        model.addAttribute("responseDTO", responseDTO);
        model.addAttribute("pageRequestDTO", pageRequestDTO);
        return "boardpost/list";
    }

    // 게시글 작성 폼
    @GetMapping("/register")
    public String registerForm(Model model, HttpSession session) {
        String redirectUrl = (String) session.getAttribute("redirectUrl");
        if (redirectUrl == null) {
            redirectUrl = "/boardpost/list";
        }
        session.setAttribute("redirectUrl", redirectUrl);

        if (!model.containsAttribute("boardPostDTO")) {
            model.addAttribute("boardPostDTO", new BoardPostDTO());
        }
        return "boardpost/register";
    }

    // 게시글 작성 처리
    @PostMapping("/register")
    public String registerPost(@ModelAttribute BoardPostDTO boardPostDTO,
                               @AuthenticationPrincipal CustomUserDetails customUserDetails,
                               Model model,
                               HttpSession session) {

        if (customUserDetails == null) {
            String redirectUrl = (String) session.getAttribute("redirectUrl");
            if (redirectUrl == null) {
                redirectUrl = "/boardpost/list";
            }
            session.setAttribute("redirectUrl", redirectUrl);
            return "redirect:/member/login";
        }

        MemberDTO memberDTO = customUserDetails.getMemberDTO();

        // 공지글 작성 권한 체크 (관리자만 가능)
        if (boardPostDTO.isNotice() && !isAdmin(memberDTO)) {
            model.addAttribute("boardPostDTO", boardPostDTO);
            model.addAttribute("errorMessage", "공지글은 관리자만 작성할 수 있습니다.");
            return "boardpost/register";
        }

        try {
            Integer postId = boardService.register(boardPostDTO, memberDTO);
            return "redirect:/boardpost/view/" + postId;
        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("boardPostDTO", boardPostDTO);
            model.addAttribute("errorMessage", e.getMessage());
            return "boardpost/register";
        }
    }

    // 게시글 조회
    @GetMapping("/view/{postId}")
    public String view(@PathVariable("postId") Integer postId, Model model) {
        BoardPostDTO dto = boardService.readOne(postId);
        List<BoardCommentDTO> comments = boardCommentService.getCommentsByPostId(postId);

        model.addAttribute("dto", dto);
        model.addAttribute("comments", comments);
        model.addAttribute("newComment", new BoardCommentDTO());

        return "boardpost/view";
    }

    // 게시글 수정 폼
    @GetMapping("/edit/{postId}")
    public String editForm(@PathVariable("postId") Integer postId,
                           @AuthenticationPrincipal CustomUserDetails currentUserDetails,
                           Model model) {

        if (currentUserDetails == null) {
            return "redirect:/member/login";
        }

        BoardPostDTO dto = boardService.readOne(postId);

        MemberDTO memberDTO = currentUserDetails.getMemberDTO();

        // 작성자 검사
        boolean isAuthor = dto.getWriterName() != null && dto.getWriterName().equals(memberDTO.getLoginId());
        boolean isAdmin = isAdmin(memberDTO);

        // 공지글이면 관리자만 수정 가능, 아니면 작성자만 수정 가능
        if ((dto.isNotice() && !isAdmin) || (!dto.isNotice() && !isAuthor)) {
            model.addAttribute("errorMessage", "이 게시글을 수정할 권한이 없습니다.");
            return "redirect:/boardpost/view/" + postId;
        }

        model.addAttribute("boardPostDTO", dto);
        return "boardpost/edit";
    }

    // 게시글 수정 처리
    @PostMapping("/edit/{postId}")
    public String editPost(@PathVariable("postId") Integer postId,
                           @ModelAttribute BoardPostDTO boardPostDTO,
                           @AuthenticationPrincipal CustomUserDetails currentUserDetails,
                           Model model) {

        if (currentUserDetails == null) {
            return "redirect:/member/login";
        }

        MemberDTO memberDTO = currentUserDetails.getMemberDTO();

        // 공지글 작성 권한 체크 (관리자만 수정 가능)
        if (boardPostDTO.isNotice() && !isAdmin(memberDTO)) {
            model.addAttribute("boardPostDTO", boardPostDTO);
            model.addAttribute("errorMessage", "공지글은 관리자만 수정할 수 있습니다.");
            return "boardpost/edit";
        }

        try {
            boardService.update(postId, boardPostDTO, memberDTO);
            return "redirect:/boardpost/view/" + postId;
        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("boardPostDTO", boardPostDTO);
            model.addAttribute("errorMessage", e.getMessage());
            return "boardpost/edit";
        }
    }

    // 게시글 삭제
    @PostMapping("/delete/{postId}")
    public String deletePost(@PathVariable("postId") Integer postId,
                             @AuthenticationPrincipal CustomUserDetails currentUserDetails,
                             RedirectAttributes redirectAttributes) {

        if (currentUserDetails == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "로그인 후 게시글을 삭제할 수 있습니다.");
            return "redirect:/member/login";
        }

        MemberDTO memberDTO = currentUserDetails.getMemberDTO();
        BoardPostDTO dto = boardService.readOne(postId);

        boolean isAuthor = dto.getWriterName() != null && dto.getWriterName().equals(memberDTO.getLoginId());
        boolean isAdmin = isAdmin(memberDTO);

        // 공지글이면 관리자만 삭제 가능, 아니면 작성자만 삭제 가능
        if ((dto.isNotice() && !isAdmin) || (!dto.isNotice() && !(isAuthor || isAdmin))) {
            redirectAttributes.addFlashAttribute("errorMessage", "이 게시글을 삭제할 권한이 없습니다.");
            return "redirect:/boardpost/view/" + postId;
        }

        try {
            boardService.delete(postId, memberDTO);
            redirectAttributes.addFlashAttribute("message", "게시글이 성공적으로 삭제되었습니다.");
            return "redirect:/boardpost/list";
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/boardpost/view/" + postId;
        }
    }
}
