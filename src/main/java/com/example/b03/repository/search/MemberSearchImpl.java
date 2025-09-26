package com.example.b03.repository.search;

import com.example.b03.domain.Member;
import com.example.b03.domain.QMember; // QueryDSL Q-Class 임포트
import com.example.b03.dto.MemberDTO;
import com.example.b03.dto.MemberPageRequestDTO;
import com.example.b03.dto.MemberPageResponseDTO;
import com.example.b03.repository.MemberRepository;
import com.querydsl.core.BooleanBuilder; // QueryDSL BooleanBuilder 임포트
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Log4j2 // 로그 사용을 위한 어노테이션
public class MemberSearchImpl implements MemberSearch {

    private final MemberRepository memberRepository;

    @Override
    public MemberPageResponseDTO<MemberDTO> searchAll(MemberPageRequestDTO pageRequestDTO) {
        log.info("회원 검색 요청 DTO: {}", pageRequestDTO); // 요청 DTO 로깅

        // 페이지 요청 정보 (페이지 번호, 페이지 크기)를 사용하여 Pageable 객체 생성
        // 기본 정렬을 memberNo 필드의 내림차순(desc)으로 설정 (최신 회원 먼저 보이도록)
        Pageable pageable = pageRequestDTO.getPageable("memberNo");

        // QueryDSL을 사용하여 동적 쿼리 생성
        BooleanBuilder booleanBuilder = new BooleanBuilder();
        QMember qMember = QMember.member; // QMember 인스턴스 생성

        // 기본 조건: isDeleted가 false인(활성) 회원만 검색
//        booleanBuilder.and(qMember.isDeleted.eq(false));

        String type = pageRequestDTO.getType();
        String keyword = pageRequestDTO.getKeyword();

        // 검색 유형과 키워드가 제공된 경우
        if (type != null && keyword != null && !keyword.trim().isEmpty()) {
            // 키워드 대소문자 무시 (Lower-cased keyword for case-insensitive search)
            String lowerCaseKeyword = keyword.toLowerCase();

            // 검색 유형에 따라 조건 추가
            switch (type) {
                case "n": // 이름(name)으로 검색
                    booleanBuilder.and(qMember.name.containsIgnoreCase(lowerCaseKeyword));
                    break;
                case "t": // 회원 유형(membershipTypeName)으로 검색
                    // Member 엔티티가 MembershipType 엔티티와 관계를 맺고, MembershipType에 typeName 필드가 있다고 가정합니다.
                    // 만약 Member 엔티티에 membershipTypeName 필드가 직접 있다면 qMember.membershipTypeName.containsIgnoreCase(lowerCaseKeyword) 로 변경하세요.
                    booleanBuilder.and(qMember.membershipType.typeName.containsIgnoreCase(lowerCaseKeyword));
                    break;
                case "tn": // 이름(name) 또는 회원 유형(membershipTypeName)으로 검색
                    booleanBuilder.and(
                            qMember.name.containsIgnoreCase(lowerCaseKeyword)
                                    .or(qMember.membershipType.typeName.containsIgnoreCase(lowerCaseKeyword))
                    );
                    break;
            }
        }

        // JPA Repository의 findAll 메서드에 QueryDSL Predicate (BooleanBuilder)와 Pageable 전달
        // memberRepository는 JpaRepository와 QuerydslPredicateExecutor를 상속해야 합니다.
        Page<Member> result = memberRepository.findAll(booleanBuilder, pageable);

        // 디버깅 로그: 레포지토리에서 반환된 총 요소 수 확인
        log.info("디버그: MemberRepository에서 반환된 총 회원 수: {}", result.getTotalElements());
        log.info("디버그: MemberRepository에서 반환된 현재 페이지 회원 목록 수: {}", result.getContent().size());

        // Page<Member> 결과를 List<MemberDTO>로 변환
        List<MemberDTO> dtoList = result.getContent().stream()
                .map(MemberDTO::fromEntity) // MemberDTO.fromEntity() 메서드를 사용하여 엔티티를 DTO로 변환
                .collect(Collectors.toList());

        // ⭐ MemberPageResponseDTO의 from 팩토리 메서드를 사용하여 객체 생성 및 반환 ⭐
        // 이 메서드 내부에서 페이지네이션 관련 필드들이 자동으로 계산됩니다.
        return MemberPageResponseDTO.from(pageRequestDTO, dtoList, (int)result.getTotalElements());
    }
}
