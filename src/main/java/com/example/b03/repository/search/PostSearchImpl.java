package com.example.b03.repository.search;

import com.example.b03.domain.Post;
import com.example.b03.domain.PostJobCategory;
import com.example.b03.domain.QPost;
import com.example.b03.domain.QPostJobCategory;
import com.example.b03.domain.QCompanyInfo; // QCompanyInfo 임포트 추가
import com.example.b03.dto.PostDTO;
import com.example.b03.dto.PostPageRequestDTO;
import com.example.b03.dto.PostPageResponseDTO;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.JPQLQuery;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.support.QuerydslRepositorySupport;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PostSearchImpl extends QuerydslRepositorySupport implements PostSearch {

    public PostSearchImpl() {
        super(Post.class);
    }

    @Override
    public PostPageResponseDTO<PostDTO> search(PostPageRequestDTO requestDTO, Integer categoryId) {
        QPost post = QPost.post;
        QPostJobCategory postJobCategory = QPostJobCategory.postJobCategory;
        QCompanyInfo companyInfo = QCompanyInfo.companyInfo; // QCompanyInfo 선언

        Pageable pageable = requestDTO.getPageable("postId");

        // ✅ 핵심 수정: CompanyInfo 엔티티를 fetchJoin으로 함께 로딩합니다.
        JPQLQuery<Post> query = from(post)
                .join(post.company, companyInfo).fetchJoin();

        BooleanBuilder booleanBuilder = new BooleanBuilder();

        // 삭제되지 않은 게시물만 조회 (기존 로그의 postId > ? 대신 명시적인 조건 추가)
        booleanBuilder.and(post.isDeleted.isFalse());

        // 검색 조건
        if (requestDTO.getType() != null && requestDTO.getKeyword() != null) {
            String keyword = requestDTO.getKeyword();
            String type = requestDTO.getType();
            BooleanBuilder searchBuilder = new BooleanBuilder(); // 검색 조건 전용 Builder

            switch (type) {
                case "t" -> searchBuilder.or(post.title.containsIgnoreCase(keyword));
                case "s" -> searchBuilder.or(post.salary.containsIgnoreCase(keyword));
                case "c" -> searchBuilder.or(post.company.companyName.containsIgnoreCase(keyword));
                case "cs" -> {
                    searchBuilder.or(post.company.companyName.containsIgnoreCase(keyword));
                    searchBuilder.or(post.salary.containsIgnoreCase(keyword));
                }
            }
            booleanBuilder.and(searchBuilder); // 검색 조건을 메인 빌더에 추가
        }

        // 카테고리 필터링
        if (categoryId != null && categoryId > 0) {
            // 카테고리 필터링 시 PostJobCategory 테이블과 조인 필요
            // distinct()를 사용하여 중복된 Post를 방지합니다.
            query.leftJoin(post.postJobCategories, postJobCategory)
                    .leftJoin(postJobCategory.jobCategory) // JobCategory 엔티티까지 조인 (getName() 접근 위함)
                    .where(postJobCategory.jobCategory.jobCategoryId.eq(categoryId));
        }

        query.where(booleanBuilder);
        query.orderBy(post.postId.desc()); // 정렬 기준 명시

        // 페이지네이션 적용
        List<Post> resultList = getQuerydsl().applyPagination(pageable, query).fetch();
        long totalCount = query.fetchCount(); // count 쿼리는 fetch join 없이 실행됨

        // 직무명 매핑 (이 로직은 그대로 유지)
        List<Integer> postIds = resultList.stream()
                .map(Post::getPostId)
                .collect(Collectors.toList());

        final Map<Integer, List<String>> postIdToJobNames;

        if (!postIds.isEmpty()) {
            List<PostJobCategory> postJobCategories = from(postJobCategory)
                    .join(postJobCategory.jobCategory) // JobCategory 이름 가져오기 위해 조인
                    .where(postJobCategory.post.postId.in(postIds))
                    .fetch();

            postIdToJobNames = postJobCategories.stream()
                    .collect(Collectors.groupingBy(
                            pjc -> pjc.getPost().getPostId(),
                            Collectors.mapping(pjc -> pjc.getJobCategory().getName(), Collectors.toList())
                    ));
        } else {
            postIdToJobNames = Map.of();
        }

        List<PostDTO> dtoList = resultList.stream()
                .map(postEntity -> {
                    // toDTO 메서드는 이제 CompanyInfo가 이미 로드된 Post 엔티티를 받게 됩니다.
                    PostDTO dto = toDTO(postEntity);
                    dto.setJobCategoryNames(postIdToJobNames.getOrDefault(postEntity.getPostId(), List.of()));
                    return dto;
                })
                .collect(Collectors.toList());

        return PostPageResponseDTO.<PostDTO>withAll()
                .pageRequestDTO(requestDTO)
                .dtoList(dtoList)
                .total((int) totalCount)
                .build();
    }

    // toDTO 메서드는 PostServiceImpl에도 있지만, PostSearchImpl 내부에서 사용하기 위해 유지합니다.
    // 이는 QueryDSL이 엔티티를 반환한 후 DTO로 변환하는 시점에 CompanyInfo를 안전하게 접근하기 위함입니다.
    private PostDTO toDTO(Post post) {
        String companyImageUrl = null;
        // fetchJoin 덕분에 post.getCompany()는 null이 아니고, 초기화된 상태일 것입니다.
        if (post.getCompany() != null) {
            companyImageUrl = post.getCompany().getImageUrl();
        }

        return PostDTO.builder()
                .postId(post.getPostId())
                .memberNo(post.getCompany().getMember().getMemberNo())
                .companyMemberNo(post.getCompany().getMemberNo()) // Assuming CompanyInfo has getMemberNo()
                .companyName(post.getCompany().getCompanyName())
                .location(post.getCompany().getAddress()) // 회사 주소를 사용하도록 수정
                .companyPhone(post.getCompany().getMember().getPhone())
                .companyImageUrl(companyImageUrl)
                .title(post.getTitle())
                .description(post.getDescription())
                .salary(post.getSalary())
                .deadline(post.getDeadline())
                .postedDate(post.getPostedDate())
                .updatedDate(post.getUpdatedDate())
                .createdAt(post.getCreatedAt())
                .updatedAtEntity(post.getUpdatedAt())
                .isDeleted(post.getIsDeleted())
                .build();
    }
}
