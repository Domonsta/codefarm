package com.example.b03.controller;

import com.example.b03.dto.*;
import com.example.b03.service.CompanyInfoService;
import com.example.b03.service.CompanyJobCategoryService;
import com.example.b03.service.JobCategoryService;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile; // ⭐ 추가: MultipartFile 임포트

import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Controller
@Log4j2
@RequiredArgsConstructor
@RequestMapping("/company")
public class CompanyInfoController {

    private final CompanyInfoService companyInfoService;
    private final CompanyJobCategoryService companyJobCategoryService;
    private final JobCategoryService jobCategoryService;

    // 검색 포함 목록
    @GetMapping("/list")
    public String list(@ModelAttribute PageRequestDTO pageRequestDTO, Model model) {
        if (pageRequestDTO == null) {
            pageRequestDTO = PageRequestDTO.builder().page(1).size(10).build();
        }

        PageResponseDTO<CompanyInfoDTO> responseDTO = companyInfoService.search(pageRequestDTO);
        model.addAttribute("responseDTO", responseDTO);
        return "company/list";
    }

    @GetMapping("/read")
    public String read(@RequestParam("memberNo") Integer memberNo,
                       @ModelAttribute PageRequestDTO pageRequestDTO,
                       Model model) {
        try {
            CompanyInfoDTO dto = companyInfoService.getByMemberNo(memberNo);
            List<CompanyJobCategoryDTO> selectedJobCategories = companyJobCategoryService.getCategoriesByMemberNo(memberNo);

            List<String> selectedNames = selectedJobCategories.stream()
                    .map(CompanyJobCategoryDTO::getJobCategoryName)
                    .collect(Collectors.toList());

            dto.setJobCategoryNames(selectedNames);

            model.addAttribute("dto", dto);
            model.addAttribute("pageRequestDTO", pageRequestDTO);
        } catch (NoSuchElementException e) {
            log.error("❌ 회사 정보 조회 실패 (read): {}", e.getMessage());
            return "redirect:/company/list";
        }

        return "company/read";
    }

    @GetMapping("/modify")
    public String modify(@RequestParam("memberNo") Integer memberNo,
                         @ModelAttribute PageRequestDTO pageRequestDTO,
                         Model model) {
        try {
            CompanyInfoDTO dto = companyInfoService.getByMemberNo(memberNo);
            List<CompanyJobCategoryDTO> selectedJobCategories = companyJobCategoryService.getCategoriesByMemberNo(memberNo);
            List<JobCategoryDTO> allJobCategories = jobCategoryService.getAll();

            List<Integer> selectedIds = selectedJobCategories.stream()
                    .map(CompanyJobCategoryDTO::getJobCategoryId)
                    .collect(Collectors.toList());

            model.addAttribute("dto", dto);
            model.addAttribute("jobCategories", allJobCategories);
            model.addAttribute("selectedJobCategoryIds", selectedIds);
            model.addAttribute("pageRequestDTO", pageRequestDTO);
        } catch (NoSuchElementException e) {
            log.error("❌ 회사 정보 조회 실패 (modify): {}", e.getMessage());
            return "redirect:/company/list";
        }

        return "company/modify";
    }


    // 수정 처리
    @PostMapping("/modify")
    public String modifySubmit(@ModelAttribute CompanyInfoDTO dto,
                               @RequestParam(value = "jobCategoryIds", required = false) List<Integer> jobCategoryIds,
                               @RequestParam(value = "companyLogoFile", required = false) MultipartFile companyLogoFile, // ⭐ 추가: 파일 파라미터
                               @ModelAttribute PageRequestDTO pageRequestDTO) {

        log.info("✏️ Modify: memberNo={}, name={}", dto.getMemberNo(), dto.getCompanyName());

        // 1. CompanyInfo 일반 정보 업데이트
        companyInfoService.update(dto);

        // 2. 회사 로고 이미지 업데이트 (파일이 존재하면)
        if (companyLogoFile != null && !companyLogoFile.isEmpty()) {
            try {
                companyInfoService.updateCompanyLogo(dto.getMemberNo(), companyLogoFile);
                log.info("기업 로고 파일 업데이트 성공: memberNo={}", dto.getMemberNo());
            } catch (Exception e) {
                log.error("기업 로고 파일 업데이트 실패: memberNo={}, 에러: {}", dto.getMemberNo(), e.getMessage());
                // 에러 처리: 사용자에게 메시지를 보여주거나, 로깅만 하고 진행할지 결정
            }
        }


        // 3. 직무 카테고리 업데이트
        if (jobCategoryIds == null) {
            jobCategoryIds = Collections.emptyList();
        }
        companyJobCategoryService.registerCategories(dto.getMemberNo(), jobCategoryIds);

        // 마이페이지로 리다이렉트하거나 수정된 기업 정보 read 페이지로 리다이렉트
        return "redirect:/company/read?memberNo=" + dto.getMemberNo();
    }

    // 🗑삭제
    @PostMapping("/remove")
    public String remove(@RequestParam("memberNo") Integer memberNo,
                         @ModelAttribute PageRequestDTO pageRequestDTO) {
        try {
            companyInfoService.delete(memberNo);
            log.info("🗑️ 삭제 완료: memberNo={}", memberNo);
        } catch (NoSuchElementException e) {
            log.warn("⚠️ 삭제 실패: {}", e.getMessage());
        }

        return "redirect:/company/list?page=" + pageRequestDTO.getPage()
                + "&size=" + pageRequestDTO.getSize()
                + "&type=" + (pageRequestDTO.getType() == null ? "" : pageRequestDTO.getType())
                + "&keyword=" + (pageRequestDTO.getKeyword() == null ? "" : pageRequestDTO.getKeyword());
    }

    // 등록 폼
    @GetMapping("/register")
    public String registerForm(@RequestParam("memberNo") Integer memberNo, Model model) {
        List<JobCategoryDTO> jobCategories = jobCategoryService.getAll();
        model.addAttribute("jobCategories", jobCategories);
        model.addAttribute("memberNo", memberNo);
        // 등록 폼에서는 기존 이미지가 없으므로 imageUrl을 비워둠
        model.addAttribute("dto", CompanyInfoDTO.builder().memberNo(memberNo).build()); // 빈 DTO 전달
        return "company/register";
    }

    // 등록 처리
    @PostMapping("/register")
    public String registerSubmit(@RequestParam("memberNo") Integer memberNo,
                                 @ModelAttribute CompanyInfoDTO dto,
                                 @RequestParam(value = "jobCategoryIds", required = false) List<Integer> jobCategoryIds,
                                 @RequestParam(value = "companyLogoFile", required = false) MultipartFile companyLogoFile) { // ⭐ 추가: 파일 파라미터

        dto.setMemberNo(memberNo); // 혹시 모르니 명시적으로 지정
        log.info("🆕 등록 요청: memberNo={}, 회사명={}", memberNo, dto.getCompanyName());

        CompanyInfoDTO savedDTO = companyInfoService.register(dto); // 먼저 CompanyInfo를 저장 (imageUrl 없이)

        // 이미지 파일이 존재하면 별도로 로고 업데이트 메서드 호출
        if (companyLogoFile != null && !companyLogoFile.isEmpty()) {
            try {
                companyInfoService.updateCompanyLogo(savedDTO.getMemberNo(), companyLogoFile);
                log.info("기업 로고 파일 초기 등록 성공: memberNo={}", savedDTO.getMemberNo());
            } catch (Exception e) {
                log.error("기업 로고 파일 초기 등록 실패: memberNo={}, 에러: {}", savedDTO.getMemberNo(), e.getMessage());
                // 에러 처리
            }
        }

        if (jobCategoryIds != null && !jobCategoryIds.isEmpty()) {
            companyJobCategoryService.registerCategories(savedDTO.getMemberNo(), jobCategoryIds);
        }

        return "redirect:/member/mypage"; // 등록 후 마이페이지로 이동
    }
}