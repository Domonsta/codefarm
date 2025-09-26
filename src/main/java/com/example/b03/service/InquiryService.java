// src/main/java/com/example/b03/service/InquiryService.java
package com.example.b03.service;

import com.example.b03.dto.InquiryListDTO;
import com.example.b03.dto.InquiryPageRequestDTO;
import com.example.b03.dto.InquiryPageResponseDTO;

public interface InquiryService {

    Integer register(InquiryListDTO inquiryListDTO);

    InquiryListDTO readOne(Integer inquiryId);

    void modify(InquiryListDTO inquiryListDTO);

    void remove(Integer inquiryId);

    // 메서드가 InquiryServiceImpl의 list 메서드와 정확히 일치해야 함
    InquiryPageResponseDTO<InquiryListDTO> list(InquiryPageRequestDTO inquiryPageRequestDTO);
}