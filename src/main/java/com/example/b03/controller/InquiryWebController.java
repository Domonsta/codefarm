package com.example.b03.controller;

import com.example.b03.domain.Member;
import com.example.b03.dto.InquiryListDTO;
import com.example.b03.dto.InquiryPageRequestDTO;
import com.example.b03.dto.InquiryPageResponseDTO;
import com.example.b03.dto.InquiryCommentResponseDTO; // 댓글 DTO 임포트
import com.example.b03.security.service.CustomUserDetails;
import com.example.b03.service.InquiryService;
import com.example.b03.service.InquiryCommentService; // 댓글 서비스 임포트
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List; // List 임포트

@Controller
@RequestMapping("/inquiry")
@RequiredArgsConstructor
@Log4j2
public class InquiryWebController {

    private final InquiryService inquiryService;
    private final InquiryCommentService inquiryCommentService; // InquiryCommentService 주입

    // 문의 목록 페이지 (GET /inquiry/list)
    @GetMapping("/list")
    public void list(InquiryPageRequestDTO inquiryPageRequestDTO, Model model) {
        log.info("GET /inquiry/list ... pageRequestDTO: " + inquiryPageRequestDTO);
        InquiryPageResponseDTO<InquiryListDTO> responseDTO = inquiryService.list(inquiryPageRequestDTO);

        // dtoList의 memberNo 값 확인
        responseDTO.getDtoList().forEach(dto -> log.info("Inquiry ID: " + dto.getInquiryId() + ", MemberNo: " + dto.getMemberNo()));

        model.addAttribute("responseDTO", responseDTO);
        model.addAttribute("pageRequestDTO", inquiryPageRequestDTO);
    }

    // 새 문의 등록 폼 페이지 (GET /inquiry/register)
    @GetMapping("/register")
    public void registerGet() {
        log.info("GET /inquiry/register ... 등록 폼 페이지 요청");
    }

    // 새 문의 등록 처리 및 리다이렉트 (POST /inquiry/register)
    @PostMapping("/register")
    public String registerPost(@Valid InquiryListDTO inquiryListDTO,
                               RedirectAttributes redirectAttributes) {
        log.info("POST /inquiry/register ... 등록 처리 요청: " + inquiryListDTO);
        Integer inquiryId = inquiryService.register(inquiryListDTO);
        redirectAttributes.addFlashAttribute("result", inquiryId + "번 문의글이 성공적으로 등록되었습니다! 🎉");
        return "redirect:/inquiry/read?inquiryId=" + inquiryId;
    }

    // 특정 문의 상세 조회 페이지 (GET /inquiry/read)
    @GetMapping("/read")
    public void read(@ModelAttribute("pageRequestDTO") InquiryPageRequestDTO pageRequestDTO,
                     @RequestParam("inquiryId") Integer inquiryId,
                     Model model,
                     @AuthenticationPrincipal CustomUserDetails customUserDetails) { // CustomUserDetails 추가
        log.info("GET /inquiry/read ... ID: " + inquiryId + ", PageRequest: " + pageRequestDTO);

        // 1. 문의글 상세 정보 가져오기
        InquiryListDTO inquiryDTO = inquiryService.readOne(inquiryId);
        model.addAttribute("inquiryDTO", inquiryDTO);

        // 2. 해당 문의글의 댓글 목록 가져오기
        List<InquiryCommentResponseDTO> comments = inquiryCommentService.getCommentsForInquiry(inquiryId);
        model.addAttribute("comments", comments); // 모델에 댓글 목록 추가!

        // 3. 로그인한 사용자 정보 가져와서 모델에 추가
        if (customUserDetails != null) { // 로그인한 사용자가 있을 경우에만
            Member loginMember = customUserDetails.getMember();
            model.addAttribute("memberDTO", loginMember); // memberDTO 추가
        }
    }

    // 문의 수정 폼 페이지 (GET /inquiry/modify)
    @GetMapping("/modify")
    public String modifyForm(@RequestParam("inquiryId") Integer inquiryId,
                             @ModelAttribute("pageRequestDTO") InquiryPageRequestDTO pageRequestDTO,
                             Model model) {
        log.info("GET /inquiry/modify ... 수정 폼 페이지 요청: " + inquiryId);

        // 1. 문의글 상세 조회
        InquiryListDTO inquiryDTO = inquiryService.readOne(inquiryId);
        model.addAttribute("inquiryDTO", inquiryDTO);

        // 2. 페이지 정보도 추가
        model.addAttribute("pageRequestDTO", pageRequestDTO);

        return "inquiry/modify"; // 수정 페이지를 보여줌
    }

    // 문의 수정 처리 및 리다이렉트 (POST /inquiry/modify)
    @PostMapping("/modify")
    public String modifyPost(@Valid InquiryListDTO inquiryListDTO,
                             RedirectAttributes redirectAttributes,
                             @ModelAttribute("pageRequestDTO") InquiryPageRequestDTO pageRequestDTO,
                             @AuthenticationPrincipal CustomUserDetails customUserDetails) { // CustomUserDetails 사용
        Member member = customUserDetails.getMember();  // CustomUserDetails에서 Member 객체를 가져옴

        log.info("POST /inquiry/modify ... 수정 처리 요청: " + inquiryListDTO + ", PageRequest: " + pageRequestDTO);

        // 로그인된 회원 정보가 없으면 로그인 페이지로 리다이렉트
        if (member == null) {
            log.warn("로그인되지 않은 상태로 요청: " + inquiryListDTO);
            redirectAttributes.addFlashAttribute("error", "로그인이 필요합니다.");
            return "redirect:/login";  // 로그인 페이지로 리다이렉트
        }

        log.info("로그인된 회원: " + member);

        // 1. 문의글 상세 조회
        InquiryListDTO originalInquiry = inquiryService.readOne(inquiryListDTO.getInquiryId());

        // 2. 작성자와 로그인한 사용자가 동일한지 확인
        if (!originalInquiry.getMemberNo().equals(member.getMemberNo())) {
            redirectAttributes.addFlashAttribute("error", "수정 권한이 없습니다.");
            return "redirect:/inquiry/list";  // 권한 없으면 목록 페이지로 리다이렉트
        }

        // 3. 수정 처리
        inquiryService.modify(inquiryListDTO);

        redirectAttributes.addFlashAttribute("result", inquiryListDTO.getInquiryId() + "번 문의글이 성공적으로 수정되었습니다! ✨");

        return "redirect:/inquiry/read?inquiryId=" + inquiryListDTO.getInquiryId() +
                "&page=" + pageRequestDTO.getPage() +
                "&size=" + pageRequestDTO.getSize() +
                (pageRequestDTO.getSearchType() != null && !pageRequestDTO.getSearchType().isEmpty() ? "&searchType=" + pageRequestDTO.getSearchType() : "") +
                (pageRequestDTO.getSearchKeyword() != null && !pageRequestDTO.getSearchKeyword().isEmpty() ? "&searchKeyword=" + pageRequestDTO.getSearchKeyword() : "");
    }

    // 문의 삭제 처리 및 리다이렉트 (POST /inquiry/remove)
    @PostMapping("/remove")
    public String removePost(@RequestParam("inquiryId") Integer inquiryId,
                             RedirectAttributes redirectAttributes,
                             @AuthenticationPrincipal CustomUserDetails customUserDetails) {
        log.info("POST /inquiry/remove ... 삭제 처리 요청: " + inquiryId);

        if (customUserDetails == null) {
            redirectAttributes.addFlashAttribute("error", "로그인이 필요합니다.");
            return "redirect:/login";
        }

        Member member = customUserDetails.getMember(); // 여기서 Member 추출

        // 1. 문의글 상세 조회
        InquiryListDTO originalInquiry;
        try {
            originalInquiry = inquiryService.readOne(inquiryId);
        } catch (IllegalArgumentException e) {
            log.error("삭제할 수 없는 문의글입니다. 문의글 ID: " + inquiryId, e);
            redirectAttributes.addFlashAttribute("error", "삭제할 수 없는 문의글입니다.");
            return "redirect:/inquiry/list";
        }

        // 2. 작성자 일치 확인
        if (!originalInquiry.getMemberNo().equals(member.getMemberNo())) {
            redirectAttributes.addFlashAttribute("error", "삭제 권한이 없습니다.");
            return "redirect:/inquiry/list";
        }

        // 3. 삭제 처리
        try {
            inquiryService.remove(inquiryId);
        } catch (Exception e) {
            log.error("삭제 처리에 실패했습니다. 문의글 ID: " + inquiryId, e);
            redirectAttributes.addFlashAttribute("error", "삭제 처리에 실패했습니다.");
            return "redirect:/inquiry/list";
        }

        redirectAttributes.addFlashAttribute("result", inquiryId + "번 문의글이 성공적으로 삭제되었습니다! 🗑️");
        return "redirect:/inquiry/list";
    }
}