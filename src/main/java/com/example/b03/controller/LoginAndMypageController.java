package com.example.b03.controller;

import com.example.b03.domain.Member;
import com.example.b03.dto.AdminStatsDTO;
import com.example.b03.dto.ApplicationDTO;
import com.example.b03.dto.CompanyInfoDTO;
import com.example.b03.dto.MemberDTO;
import com.example.b03.dto.MemberPageRequestDTO;
import com.example.b03.dto.MemberPageResponseDTO;
import com.example.b03.dto.PostDTO;
import com.example.b03.dto.PostPageRequestDTO;
import com.example.b03.dto.PostPageResponseDTO;
import com.example.b03.repository.MemberRepository;
import com.example.b03.security.service.CustomUserDetails;
import com.example.b03.service.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.log4j.Log4j2; // 로그 사용을 위한 임포트

import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/member")
@RequiredArgsConstructor
@Log4j2 // 로그 사용을 위한 어노테이션
public class LoginAndMypageController {

    private final MemberService memberService;
    private final ApplicationService applicationService;
    private final PostService postService;
    private final CompanyInfoService companyInfoService;
    private final PasswordEncoder passwordEncoder;
    private final MemberRepository memberRepository;

    // 로그인된 멤버 정보 반환 (없으면 null)
    private MemberDTO getLoginMember() {
        return memberService.getLoginMember();
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "message", required = false) String message,
                            Model model) {
        MemberDTO loginMember = getLoginMember();
        if (loginMember != null) {
            return "redirect:/member/main";
        }

        if (error != null) {
            model.addAttribute("error", "아이디 또는 비밀번호가 일치하지 않습니다.");
        }

        if (message != null && !message.isEmpty()) {
            model.addAttribute("message", message);
        }

        return "main/login";
    }

    @GetMapping("/join")
    public String selectJoinType() {
        return "main/join";
    }

    @GetMapping("/register")
    public String registerPage(@RequestParam("type") int type, Model model) {
        String memberTypeName = (type == 3) ? "개인" : "기업";
        if(memberTypeName.equals("기업")) {
            model.addAttribute("membershipTypeId", (byte) type);
            model.addAttribute("memberTypeName", memberTypeName);
            return "main/register2";

        }
        model.addAttribute("membershipTypeId", (byte) type);
        model.addAttribute("memberTypeName", memberTypeName);
        return "main/register1";
    }

    @GetMapping("/check-loginid")
    @ResponseBody
    public Map<String, Boolean> checkLoginId(@RequestParam String loginId) {
        boolean exists = memberService.isLoginIdDuplicate(loginId);
        return Collections.singletonMap("exists", exists);
    }

    @PostMapping("/register")
    public String submitRegister(MemberDTO dto, RedirectAttributes redirectAttributes) {
        if (memberService.isLoginIdDuplicate(dto.getLoginId())) {
            redirectAttributes.addFlashAttribute("message", "이미 사용중인 아이디입니다.");
            return "redirect:/member/register?type=" + dto.getMembershipTypeId();
        }

        if (!memberService.isValidPassword(dto.getPassword())) {
            redirectAttributes.addFlashAttribute("message", "비밀번호는 8자 이상, 영문+숫자+특수문자 포함, 같은 문자 반복 불가입니다.");
            return "redirect:/member/register?type=" + dto.getMembershipTypeId();
        }

        memberService.register(dto); // 서비스에서 암호화 처리
        redirectAttributes.addFlashAttribute("message", "회원가입이 완료되었습니다.");
        return "redirect:/member/login";
    }

    @GetMapping("/mypage")
    public String mypage(
            @RequestParam(value = "section", defaultValue = "members") String section,
            // 회원 관리 검색/페이징 파라미터 (HTML의 name 속성과 일치시켜야 함)
            @RequestParam(value = "memberPage", defaultValue = "1") int memberPage,
            @RequestParam(value = "memberSize", defaultValue = "10") int memberSize,
            @RequestParam(value = "memberType", required = false) String memberType,
            @RequestParam(value = "memberKeyword", required = false) String memberKeyword,
            // 공고 관리 검색/페이징 파라미터 (HTML의 name 속성과 일치시켜야 함)
            @RequestParam(value = "postPage", defaultValue = "1") int postPage,
            @RequestParam(value = "postSize", defaultValue = "10") int postSize,
            @RequestParam(value = "postType", required = false) String postType,
            @RequestParam(value = "postKeyword", required = false) String postKeyword,
            Model model) {

        MemberDTO loginMember = getLoginMember();

        if (loginMember == null || Boolean.TRUE.equals(loginMember.getIsDeleted())) {
            model.addAttribute("error", "로그인 후 이용 가능합니다.");
            return "mypage/mypage-guest";
        }

        model.addAttribute("member", loginMember);
        model.addAttribute("section", section); // 현재 활성화될 섹션 (JS에서 사용)

        Byte typeId = loginMember.getMembershipTypeId();
        if (typeId == null) {
            model.addAttribute("error", "회원 유형 정보가 없습니다.");
            return "mypage/mypage-guest";
        }

        switch (typeId) {
            case 1 -> { // 관리자
                // --- 1. 공고 관리 데이터 처리 ---
                // 공고 검색 폼에서 사용할 PostPageRequestDTO 생성 및 모델에 추가
                PostPageRequestDTO postPageRequest = PostPageRequestDTO.builder()
                        .page(postPage)
                        .size(postSize)
                        .type(postType) // URL 파라미터 postType 사용
                        .keyword(postKeyword) // URL 파라미터 postKeyword 사용
                        .build();

                PostPageResponseDTO<PostDTO> postResult = postService.getPagedPosts(postPageRequest);
                model.addAttribute("postResult", postResult);
                // HTML에서 'pageRequestDTO' 이름으로 PostPageRequestDTO를 찾기 때문에 해당 객체를 모델에 추가
                model.addAttribute("pageRequestDTO", postPageRequest);


                // --- 2. 회원 관리 데이터 처리 ---
                // 회원 검색 폼에서 사용할 MemberPageRequestDTO 생성 및 모델에 추가
                MemberPageRequestDTO memberPageRequest = MemberPageRequestDTO.builder()
                        .page(memberPage)
                        .size(memberSize)
                        .type(memberType) // URL 파라미터 memberType 사용
                        .keyword(memberKeyword) // URL 파라미터 memberKeyword 사용
                        .build();

                MemberPageResponseDTO<MemberDTO> memberResult = memberService.getPagedMembers(memberPageRequest);
                model.addAttribute("memberResult", memberResult);
                // HTML에서 'memberSearchRequestDTO' 이름으로 MemberPageRequestDTO를 찾기 때문에 해당 객체를 모델에 추가
                model.addAttribute("memberSearchRequestDTO", memberPageRequest);

                // 디버깅 로그: 최종적으로 모델에 추가되는 memberResult의 총 페이지 수 확인
                log.info("디버그: 최종 MemberPageResponseDTO 총 페이지 수: {}", memberResult.getTotalPage());
                log.info("디버그: 최종 MemberPageResponseDTO 시작 페이지: {}", memberResult.getStart());
                log.info("디버그: 최종 MemberPageResponseDTO 끝 페이지: {}", memberResult.getEnd());
                log.info("디버그: 최종 MemberPageResponseDTO 이전 버튼 활성: {}", memberResult.isPrev());
                log.info("디버그: 최종 MemberPageResponseDTO 다음 버튼 활성: {}", memberResult.isNext());


                // --- 3. 통계 데이터 처리 ---
                AdminStatsDTO stats = AdminStatsDTO.builder()
                        .totalMembers(memberResult.getTotal()) // MemberPageResponseDTO에서 가져옴
                        .totalPosts(postResult.getTotal()) // PostPageResponseDTO에서 가져옴
                        .totalApplications(applicationService.getAllApplications().size()) // 모든 지원 수
                        .build();
                model.addAttribute("stats", stats);

                return "mypage/mypage-admin";
            }
            case 3 -> { // 개인 회원
                List<ApplicationDTO> applications = applicationService.getApplicationsByMember(loginMember.getMemberNo());
                model.addAttribute("applications", applications);
                return "mypage/mypage-user";
            }
            case 2 -> { // 기업 회원
                try {
                    CompanyInfoDTO companyInfo = companyInfoService.getByMemberNo(loginMember.getMemberNo());
                    model.addAttribute("companyInfo", companyInfo);
                } catch (NoSuchElementException e) {
                    CompanyInfoDTO emptyInfo = new CompanyInfoDTO();
                    emptyInfo.setMemberNo(loginMember.getMemberNo());
                    model.addAttribute("companyInfo", emptyInfo);
                }

                List<PostDTO> posts = postService.getPostsByCompany(loginMember.getMemberNo());
                model.addAttribute("posts", posts);

                List<ApplicationDTO> applications = applicationService.getApplicationsByCompany(loginMember.getMemberNo());

                List<Map<String, Object>> applicantInfos = applications.stream().map(app -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("applicationId", app.getApplicationId());
                    map.put("postId", app.getPostId());
                    map.put("postTitle", app.getPostTitle());
                    map.put("filePath", app.getFilePath());
                    map.put("submittedAt", app.getSubmittedAt());

                    memberService.getByMemberNo(app.getMemberNo()).ifPresent(applicant -> {
                        map.put("applicantName", applicant.getName());
                        map.put("applicantPhone", applicant.getPhone());
                    });

                    return map;
                }).collect(Collectors.toList());

                model.addAttribute("applicants", applicantInfos);
                return "mypage/mypage-company";
            }
            default -> {
                return "mypage/mypage-guest";
            }
        }
    }

    @PostMapping("/admin/member/remove/{memberNo}")
    public String delete(@PathVariable Integer memberNo) {
        memberService.delete(memberNo);
        return "redirect:/member/mypage?section=members";
    }

    @PostMapping("/admin/member/stop/{memberNo}")
    public String deactivateMember(@PathVariable Integer memberNo) {
        memberService.deactivateMember(memberNo);
        return "redirect:/member/mypage?section=members";
    }

    @PostMapping("/admin/member/re/{memberNo}")
    public String reMember(@PathVariable Integer memberNo) {
        memberService.reactivateMember(memberNo);
        return "redirect:/member/mypage?section=members";
    }


    @PostMapping("/admin/post/remove/{postId}")
    public String deletePost(@PathVariable Integer postId) {
        postService.deletePost(postId);
        return "redirect:/member/mypage?section=posts";
    }

    @GetMapping("/applicants/{postId}")
    public String viewApplicantsForPost(@PathVariable Integer postId,
                                        Model model,
                                        RedirectAttributes redirectAttributes) {
        MemberDTO loginMember = getLoginMember();

        if (loginMember == null || loginMember.getMembershipTypeId() != 2) {
            redirectAttributes.addFlashAttribute("error", "접근 권한이 없습니다.");
            return "redirect:/member/login";
        }

        PostDTO post = postService.getPostById(postId);
        if (post == null || !post.getCompanyMemberNo().equals(loginMember.getMemberNo())) {
            redirectAttributes.addFlashAttribute("error", "해당 공고에 접근할 수 없습니다.");
            return "redirect:/member/mypage";
        }

        List<Map<String, Object>> applicants = applicationService.getApplicationsWithMemberInfoByPostAndCompany(postId, loginMember.getMemberNo());
        model.addAttribute("post", post);
        model.addAttribute("applicants", applicants);
        return "mypage/applicants-for-post";
    }

    @GetMapping("/main")
    public String mainPage(Model model) {
        MemberDTO loginMember = getLoginMember();
        if (loginMember != null) {
            model.addAttribute("name", loginMember.getName());
        }
        return "main/main";
    }

    @GetMapping("/modify")
    public String showEditForm(Model model) {
        MemberDTO loginMember = getLoginMember();

        if (loginMember == null) {
            return "redirect:/member/login";
        }

        model.addAttribute("member", loginMember);

        int membershipTypeId = loginMember.getMembershipTypeId();

        if (membershipTypeId == 2) {
            return "mypage/edit-company";
        } else {
            return "mypage/edit-user";
        }
    }

    @PostMapping("/modify")
    public String updateMemberInfo(@ModelAttribute MemberDTO dto,
                                   @RequestParam String confirmPassword,
                                   RedirectAttributes redirectAttributes) {
        MemberDTO loginMember = getLoginMember();

        if (loginMember == null || !passwordEncoder.matches(confirmPassword, loginMember.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "비밀번호가 일치하지 않습니다.");
            return "redirect:/member/mypage";
        }

        dto.setMemberNo(loginMember.getMemberNo());
        dto.setLoginId(loginMember.getLoginId());
        dto.setPassword(loginMember.getPassword());
        dto.setMembershipTypeId(loginMember.getMembershipTypeId());

        memberService.update(dto);
        redirectAttributes.addFlashAttribute("message", "회원정보가 수정되었습니다.");
        return "redirect:/member/mypage";
    }

    @GetMapping("/password-change")
    public String passwordChangeForm(Model model, RedirectAttributes redirectAttributes) { // RedirectAttributes 추가
        MemberDTO loginMember = getLoginMember();
        if (loginMember == null) {
            return "redirect:/member/login";
        }

        Byte typeId = loginMember.getMembershipTypeId();
        // 관리자 (typeId == 1)는 비밀번호 변경 페이지 접근 불가
        if (typeId != null && typeId == 1) {
            redirectAttributes.addFlashAttribute("error", "관리자는 비밀번호 변경 페이지에 접근할 수 없습니다.");
            return "redirect:/member/mypage"; // 관리자의 경우 마이페이지 메인으로 리다이렉트
        }

        model.addAttribute("member", loginMember); // memberDTO 대신 member를 사용하므로 수정

        // 회원 유형에 따라 다른 비밀번호 변경 템플릿 반환
        if (typeId != null && typeId == 2) { // 기업 회원
            return "mypage/password-change-company";
        } else { // 개인 회원 (typeId == 3) 또는 기본
            return "mypage/password-change";
        }
    }

    @PostMapping("/remove")
    public String deleteMember(@RequestParam String confirmPassword,
                               RedirectAttributes redirectAttributes,
                               HttpServletRequest request) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        int memberNo = userDetails.getMember().getMemberNo(); // 또는 getId(), getUsername() 등
        Member member = memberRepository.findById(memberNo)
                .orElseThrow(() -> new IllegalArgumentException("회원 정보를 찾을 수 없습니다."));

        if (!passwordEncoder.matches(confirmPassword, member.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "비밀번호가 일치하지 않습니다.");
            return "redirect:/member/mypage";
        }

        memberService.delete(memberNo);

        // 로그아웃 처리
        SecurityContextHolder.clearContext();// 인증 정보 제거
        request.getSession().invalidate();
        redirectAttributes.addFlashAttribute("message", "회원 탈퇴가 완료되었습니다.");
        return "redirect:/member/login";
    }

    @PostMapping("/password-change")
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 RedirectAttributes redirectAttributes,
                                 HttpServletRequest request) throws ServletException {

        MemberDTO loginMember = getLoginMember();

        if (loginMember == null) {
            redirectAttributes.addFlashAttribute("error", "로그인이 필요합니다.");
            return "redirect:/member/login";
        }

        if (!passwordEncoder.matches(currentPassword, loginMember.getPassword())) {
            redirectAttributes.addFlashAttribute("error", "현재 비밀번호가 일치하지 않습니다.");
            return "redirect:/member/password-change";
        }

        if (!memberService.isValidPassword(newPassword)) {
            redirectAttributes.addFlashAttribute("error", "새 비밀번호는 8자 이상, 영문+숫자+특수문자 포함, 같은 문자 반복 불가입니다.");
            return "redirect:/member/password-change";
        }

        memberService.changePassword(loginMember.getMemberNo(), newPassword);
        request.logout();

        redirectAttributes.addFlashAttribute("message", "비밀번호가 변경되어 로그아웃 되었습니다. 다시 로그인 해주세요.");
        return "redirect:/member/login";
    }

    @GetMapping("/logined")
    public String mainLoginedPage(@RequestParam(defaultValue = "members") String section, Model model) { // 메서드 이름 변경하여 혼동 방지

        MemberDTO loginMember = getLoginMember();

        if (loginMember == null || Boolean.TRUE.equals(loginMember.getIsDeleted())) {
            model.addAttribute("error", "로그인 후 이용 가능합니다.");
            return "member/login";
        }

        model.addAttribute("member", loginMember);
        model.addAttribute("section", section);
        return "main/logined";
    }
}
