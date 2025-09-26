package com.example.b03.repository.search;

import com.example.b03.dto.MemberDTO;
import com.example.b03.dto.MemberPageRequestDTO; // ⭐ 변경: PageRequestDTO -> MemberPageRequestDTO
import com.example.b03.dto.MemberPageResponseDTO; // ⭐ 변경: PageResponseDTO -> MemberPageResponseDTO

public interface MemberSearch {

    /**
     * 회원 목록을 검색하고 페이지네이션을 적용하여 반환합니다.
     *
     * @param memberPageRequestDTO 페이지 요청 정보 (검색 유형, 검색어, 페이지 번호, 페이지 크기 포함)
     * @return MemberDTO 목록과 페이지네이션 정보를 포함하는 MemberPageResponseDTO 객체
     */
    MemberPageResponseDTO<MemberDTO> searchAll(MemberPageRequestDTO memberPageRequestDTO); // ⭐ 메서드 시그니처 변경
}
