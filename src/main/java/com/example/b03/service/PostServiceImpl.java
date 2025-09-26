package com.example.b03.service;

import com.example.b03.domain.CompanyInfo;
import com.example.b03.domain.Member;
import com.example.b03.domain.Post;
import com.example.b03.dto.PostDTO;
import com.example.b03.dto.PostPageRequestDTO;
import com.example.b03.dto.PostPageResponseDTO;
import com.example.b03.repository.CompanyInfoRepository;
import com.example.b03.repository.MemberRepository;
import com.example.b03.repository.PostJobCategoryRepository;
import com.example.b03.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final CompanyInfoRepository companyInfoRepository;
    private final MemberRepository memberRepository;
    private final PostJobCategoryRepository postJobCategoryRepository;

    @Override
    public PostDTO createPost(PostDTO dto) {
        Member member = memberRepository.findById(dto.getCompanyMemberNo())
                .orElseThrow(() -> new IllegalArgumentException("회원이 존재하지 않습니다."));

        CompanyInfo companyInfo = companyInfoRepository.findByMember_MemberNo(member.getMemberNo())
                .orElseThrow(() -> new IllegalArgumentException("기업 정보가 존재하지 않습니다."));

        Post post = Post.builder()
                .company(companyInfo)
                .title(dto.getTitle())
                .description(dto.getDescription())
                .salary(dto.getSalary())
                .location(dto.getLocation())
                .deadline(dto.getDeadline())
                .postedDate(LocalDateTime.now())
                .updatedDate(LocalDateTime.now())
                .build();

        Post saved = postRepository.save(post);
        return toDTO(saved);
    }

    @Override
    public void updatePost(PostDTO dto) {
        Post post = postRepository.findById(dto.getPostId())
                .orElseThrow(() -> new IllegalArgumentException("공고가 존재하지 않습니다."));

        post.setTitle(dto.getTitle());
        post.setDescription(dto.getDescription());
        post.setSalary(dto.getSalary());
        post.setLocation(dto.getLocation());
        post.setUpdatedDate(LocalDateTime.now());
        post.setDeadline(dto.getDeadline());
    }

    @Override
    public void deletePost(Integer postId) {
        postJobCategoryRepository.deleteByPostId(postId);
        postRepository.deleteById(postId);
    }

    @Override
    public PostDTO getPostById(Integer postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("공고가 존재하지 않습니다."));
        return toDTO(post);
    }

    @Override
    public PostDTO getPost(Integer postId) {
        return getPostById(postId);
    }

    @Override
    public List<PostDTO> getPostsByCompany(Integer memberNo) {
        return postRepository.findByCompany_Member_MemberNo(memberNo).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<PostDTO> getAllPosts() {
        return postRepository.findAllByOrderByPostedDateDesc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<PostDTO> getPostsByCategoryId(Integer categoryId) {
        List<Post> posts = postRepository.findByJobCategoryId(categoryId);
        return posts.stream().map(this::toDTO).toList();
    }

    @Override
    public PostPageResponseDTO<PostDTO> search(PostPageRequestDTO requestDTO, Integer categoryId) {

        return postRepository.search(requestDTO, categoryId);
    }

    @Override
    public PostPageResponseDTO<PostDTO> getPagedPosts(PostPageRequestDTO requestDTO) {
        Pageable pageable = requestDTO.getPageable("postId");
        Page<Post> result = postRepository.findAll(pageable);
        List<PostDTO> dtoList = result.getContent().stream()
                .map(this::toDTO)
                .toList();

        return PostPageResponseDTO.from(requestDTO, dtoList, (int) result.getTotalElements());
    }

    public List<PostDTO> getAllActivePosts() {
        List<Post> posts = postRepository.findByCompany_Member_IsDeletedFalse();
        return posts.stream().map(this::toDTO).collect(Collectors.toList());
    }

    /**
     * Post 엔티티를 PostDTO로 변환
     * CompanyInfo의 이미지 URL도 함께 PostDTO에 설정
     * @param post Post 엔티티
     * @return 변환된 PostDTO
     */
    private PostDTO toDTO(Post post) {
        // company가 null인 경우를 대비하여 방어 코드
        String companyImageUrl = null;
        if (post.getCompany() != null) {
            companyImageUrl = post.getCompany().getImageUrl();
        }

        return PostDTO.builder()
                .postId(post.getPostId())
                .memberNo(post.getCompany().getMember().getMemberNo())
                .companyMemberNo(post.getCompany().getMemberNo())
                .companyName(post.getCompany().getCompanyName())
                .companyPhone(post.getCompany().getMember().getPhone())
                .companyImageUrl(companyImageUrl) // CompanyInfo에서 이미지 URL 가져와서 설정
                .title(post.getTitle())
                .description(post.getDescription())
                .salary(post.getSalary())
                .location(post.getLocation())
                .postedDate(post.getPostedDate())
                .updatedDate(post.getUpdatedDate())
                .deadline(post.getDeadline())
                .createdAt(post.getCreatedAt())
                .updatedAtEntity(post.getUpdatedAt())
                .isDeleted(post.getIsDeleted())
                .build();
    }
}