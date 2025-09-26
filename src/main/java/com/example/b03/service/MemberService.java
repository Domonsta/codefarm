package com.example.b03.service;

import com.example.b03.dto.MemberDTO;
import com.example.b03.dto.MemberPageRequestDTO; // ⭐ MemberPageRequestDTO로 변경
import com.example.b03.dto.MemberPageResponseDTO; // ⭐ MemberPageResponseDTO로 변경

import java.util.List;
import java.util.Optional;

public interface MemberService {

    MemberDTO register(MemberDTO memberDTO);
    Optional<MemberDTO> findByLoginId(String loginId);
    Optional<MemberDTO> getByMemberNo(Integer memberNo);
    void delete(Integer memberNo);
    MemberDTO update(MemberDTO dto);

    MemberDTO getMemberByLoginId(String loginId);
    List<MemberDTO> getAllMembers();
    MemberDTO createMember(MemberDTO memberDTO);
    MemberDTO updateMember(Integer memberNo, MemberDTO memberDTO);
    boolean isLoginIdDuplicate(String loginId);
    void changePassword(Integer memberNo, String newPassword);
    void deactivateMember(Integer memberNo);
    void reactivateMember(Integer memberNo);
    boolean isValidPassword(String password);

    // getPagedMembers 메서드의 파라미터와 반환 타입을 MemberPageDTO로 변경
    MemberPageResponseDTO<MemberDTO> getPagedMembers(MemberPageRequestDTO requestDTO);

    MemberDTO getLoginMember();

}
