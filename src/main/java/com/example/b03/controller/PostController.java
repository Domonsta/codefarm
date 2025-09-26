package com.example.b03.controller;

import com.example.b03.domain.JobCategory;
import com.example.b03.dto.*;
import com.example.b03.security.service.CustomUserDetails;
import com.example.b03.service.CompanyInfoService;
import com.example.b03.service.JobCategoryService; // New service import
import com.example.b03.service.PostJobCategoryService;
import com.example.b03.service.PostService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/post")
@RequiredArgsConstructor
@Log4j2
public class PostController {

    private final PostService postService;
    private final JobCategoryService jobCategoryService; // JobCategoryService 주입
    private final PostJobCategoryService postJobCategoryService;
    private final CompanyInfoService companyInfoService;

    // 공고 등록 페이지
    @GetMapping("/register")
    public String showCreateForm(@AuthenticationPrincipal CustomUserDetails userDetails, Model model, RedirectAttributes redirectAttributes) {
        // 기업 회원만 접근 가능하도록 처리
        if (userDetails == null || userDetails.getMembershipTypeId() != 2) {
            redirectAttributes.addFlashAttribute("error", "기업회원만 이용 가능한 기능입니다.");
            return "redirect:/member/login";
        }

        // 공고 DTO 초기화
        model.addAttribute("post", new PostDTO());
        // 모든 직무 카테고리 정보 전달
        model.addAttribute("jobCategories", jobCategoryService.getAll()); // Service 메서드 호출

        // 현재 로그인한 기업 회원의 기업 정보를 조회하여 뷰에 전달
        try {
            CompanyInfoDTO companyInfo = companyInfoService.getByMemberNo(userDetails.getMemberDTO().getMemberNo());
            model.addAttribute("companyInfo", companyInfo);
        } catch (NoSuchElementException e) {
            // 기업 정보가 없는 경우 (아직 등록되지 않은 경우 등)
            log.warn("기업 정보 없음: " + e.getMessage());
            model.addAttribute("companyInfo", new CompanyInfoDTO()); // 빈 DTO 전달
        } catch (Exception e) {
            log.error("기업 정보 조회 중 오류 발생: " + e.getMessage(), e);
            model.addAttribute("companyInfo", new CompanyInfoDTO()); // 빈 DTO 전달
        }

        return "post/register";
    }

    // 공고 등록 처리
    @PostMapping("/register")
    public String createPost(@AuthenticationPrincipal CustomUserDetails userDetails,
                             @ModelAttribute PostDTO dto,
                             @RequestParam(value = "companyLogoFile", required = false) MultipartFile companyLogoFile,
                             @RequestParam List<Integer> jobCategoryIds,
                             RedirectAttributes redirectAttributes,
                             Model model) {

        if (userDetails == null) {
            redirectAttributes.addFlashAttribute("error", "로그인이 필요합니다.");
            return "redirect:/member/login";
        }

        if (userDetails.getMembershipTypeId() != 2) {
            redirectAttributes.addFlashAttribute("error", "기업회원만 공고 등록이 가능합니다.");
            return "redirect:/member/main";
        }

        if (jobCategoryIds == null || jobCategoryIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "직무 카테고리를 하나 이상 선택해주세요.");
            // 오류 발생 시 현재 입력된 DTO와 카테고리 정보를 다시 모델에 담아 폼으로 돌아가도록 합니다.
            model.addAttribute("jobCategories", jobCategoryService.getAll()); // Service 메서드 호출
            model.addAttribute("post", dto);
            try {
                CompanyInfoDTO companyInfo = companyInfoService.getByMemberNo(userDetails.getMemberDTO().getMemberNo());
                model.addAttribute("companyInfo", companyInfo);
            } catch (NoSuchElementException e) {
                model.addAttribute("companyInfo", new CompanyInfoDTO());
            } catch (Exception e) {
                log.error("기업 정보 조회 중 오류 발생 (공고 등록 실패 시): " + e.getMessage(), e);
                model.addAttribute("companyInfo", new CompanyInfoDTO());
            }
            return "post/register";
        }

        MemberDTO member = userDetails.getMemberDTO();
        dto.setCompanyMemberNo(member.getMemberNo());

//        생성한 공고에 선택된 직무 카테고리와 연결함
        try {
            PostDTO savedPost = postService.createPost(dto);
            postJobCategoryService.assignJobCategoriesToPost(savedPost.getPostId(), jobCategoryIds);

            if (companyLogoFile != null && !companyLogoFile.isEmpty()) {
                companyInfoService.updateCompanyLogo(member.getMemberNo(), companyLogoFile);
            }

            redirectAttributes.addFlashAttribute("message", "공고가 성공적으로 등록되었습니다.");
            return "redirect:/member/mypage";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        } catch (Exception e) {
            log.error("공고 등록 중 오류 발생 또는 로고 업로드 실패: " + e.getMessage(), e);
            model.addAttribute("error", "공고 등록 중 알 수 없는 오류가 발생했습니다.");
        }

        // 오류 발생 시 폼으로 다시 돌아가기 위한 데이터 설정
        model.addAttribute("jobCategories", jobCategoryService.getAll()); // Service 메서드 호출
        model.addAttribute("post", dto);
        try {
            CompanyInfoDTO companyInfo = companyInfoService.getByMemberNo(userDetails.getMemberDTO().getMemberNo());
            model.addAttribute("companyInfo", companyInfo);
        } catch (NoSuchElementException e) {
            model.addAttribute("companyInfo", new CompanyInfoDTO());
        } catch (Exception e) {
            log.error("기업 정보 조회 중 오류 발생 (공고 등록 실패 시): " + e.getMessage(), e);
            model.addAttribute("companyInfo", new CompanyInfoDTO());
        }
        return "post/register";
    }

    // 모든 공고 보기 + 직무 카테고리 필터링
    @GetMapping("/list")
    public String listPosts(@RequestParam(value = "categoryId", required = false) Integer categoryId,
                            @RequestParam(value = "page", defaultValue = "1") int page,
                            @RequestParam(value = "type", required = false) String type,
                            @RequestParam(value = "keyword", required = false) String keyword,
                            Model model) {

        PostPageRequestDTO requestDTO = PostPageRequestDTO.builder()
                .page(Math.max(1, page))
                .size(300)
                .type(type)
                .keyword(keyword)
                .categoryId(categoryId)
                .build();

        PostPageResponseDTO<PostDTO> response = postService.search(requestDTO, categoryId);

        // 각 PostDTO에 카테고리 이름 채우기
        response.getDtoList().forEach(post -> {
            List<JobCategory> categories = postJobCategoryService.getCategoriesByPostId(post.getPostId());
            if (categories == null || categories.isEmpty()) {
                post.setJobCategoryNames(List.of("직무 미정"));
            } else {
                List<String> names = categories.stream()
                        .map(JobCategory::getName)
                        .toList();
                post.setJobCategoryNames(names);
            }
        });

        model.addAttribute("result", response);
        model.addAttribute("jobCategories", jobCategoryService.getAll()); // Service 메서드 호출
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("pageRequestDTO", requestDTO);
        return "post/list";
    }

    // 공고 상세 보기
    @GetMapping("/read/{id}")
    public String viewPost(@PathVariable Integer id, Model model) {
        PostDTO post = postService.getPostById(id);

        List<String> categoryNames = postJobCategoryService.getCategoriesByPostId(id).stream()
                .map(JobCategory::getName)
                .toList();
        post.setJobCategoryNames(categoryNames);

        model.addAttribute("post", post);
        return "post/read";
    }

    // 공고 수정 폼
    @GetMapping("/modify/{id}")
    public String editPostForm(@PathVariable Integer id, Model model) {
        PostDTO post = postService.getPostById(id);

        // 선택된 직무 카테고리 목록 조회 및 DTO에 설정
        List<JobCategory> selectedCategories = postJobCategoryService.getCategoriesByPostId(id);
        List<Integer> selectedCategoryIds = selectedCategories.stream()
                .map(JobCategory::getJobCategoryId)
                .toList();
        List<String> selectedCategoryNames = selectedCategories.stream()
                .map(JobCategory::getName)
                .toList();
        post.setJobCategoryNames(selectedCategoryNames);

        // 현재 공고를 작성한 기업의 정보를 조회하여 기존 로고 표시를 위해 뷰에 전달
        try {
            CompanyInfoDTO companyInfo = companyInfoService.getByMemberNo(post.getCompanyMemberNo());
            model.addAttribute("companyInfo", companyInfo);
        } catch (NoSuchElementException e) {
            log.warn("수정하려는 공고의 기업 정보를 찾을 수 없음: " + e.getMessage());
            model.addAttribute("companyInfo", new CompanyInfoDTO()); // 빈 DTO 전달
        } catch (Exception e) {
            log.error("기업 정보 조회 중 오류 발생 (공고 수정 폼): " + e.getMessage(), e);
            model.addAttribute("companyInfo", new CompanyInfoDTO());
        }

        model.addAttribute("post", post); // 공고 정보
        model.addAttribute("jobCategories", jobCategoryService.getAll()); // Service 메서드 호출
        model.addAttribute("selectedCategoryIds", selectedCategoryIds); // 현재 선택된 직무 카테고리 ID 목록
        return "post/modify";
    }

    // 공고 수정 처리
    @PostMapping("/modify/{id}")
    public String updatePost(@PathVariable Integer id,
                             @ModelAttribute PostDTO dto,
                             @RequestParam(value = "companyLogoFile", required = false) MultipartFile companyLogoFile,
                             @RequestParam List<Integer> jobCategoryIds,
                             RedirectAttributes redirectAttributes) {
        dto.setPostId(id);
        postService.updatePost(dto);
        postJobCategoryService.assignJobCategoriesToPost(id, jobCategoryIds);

        if (companyLogoFile != null && !companyLogoFile.isEmpty()) {
            PostDTO currentPost = postService.getPostById(id);
            companyInfoService.updateCompanyLogo(currentPost.getCompanyMemberNo(), companyLogoFile);
        }

        log.info("수정된 공고의 근무지: " + dto.getLocation());

        redirectAttributes.addFlashAttribute("message", "공고가 성공적으로 수정되었습니다.");
        return "redirect:/post/read/" + id;
    }

    // 공고 삭제
    @PostMapping("/remove/{id}")
    public String deletePost(@PathVariable Integer id,
                             RedirectAttributes redirectAttributes) {
        postService.deletePost(id);
        redirectAttributes.addFlashAttribute("message", "공고가 성공적으로 삭제되었습니다.");
        return "redirect:/member/mypage";
    }
}