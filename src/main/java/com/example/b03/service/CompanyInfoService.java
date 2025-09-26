package com.example.b03.service;

import com.example.b03.dto.CompanyInfoDTO;
import com.example.b03.dto.PageRequestDTO;
import com.example.b03.dto.PageResponseDTO;
import org.springframework.web.multipart.MultipartFile; // MultipartFile 임포트 추가

public interface CompanyInfoService {
    CompanyInfoDTO register(CompanyInfoDTO dto);
    CompanyInfoDTO getByMemberNo(Integer memberNo);
    CompanyInfoDTO update(CompanyInfoDTO dto);
    void delete(Integer memberNo);

    void updateCompanyLogo(Integer memberNo, MultipartFile imageFile);

    PageResponseDTO<CompanyInfoDTO> getList(PageRequestDTO requestDTO);
    PageResponseDTO<CompanyInfoDTO> search(PageRequestDTO pageRequestDTO);
}