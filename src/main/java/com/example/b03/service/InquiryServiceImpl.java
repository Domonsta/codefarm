package com.example.b03.service;

import com.example.b03.domain.Inquiry;
import com.example.b03.domain.Member;
import com.example.b03.repository.MemberRepository;
import com.example.b03.dto.InquiryListDTO;
import com.example.b03.dto.InquiryPageRequestDTO;
import com.example.b03.dto.InquiryPageResponseDTO;
import com.example.b03.repository.InquiryRepository;
import com.example.b03.repository.InquiryCommentRepository; // ⭐️ 추가: InquiryCommentRepository 임포트!
// import com.example.b03.repository.search.InquirySearch; // 이 임포트는 현재 사용하지 않으므로 주석 처리 또는 삭제
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.modelmapper.PropertyMap;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
@Log4j2
@RequiredArgsConstructor
public class InquiryServiceImpl implements InquiryService {

    private final InquiryRepository inquiryRepository;
    private final MemberRepository memberRepository;
    private final InquiryCommentRepository inquiryCommentRepository;
    private final ModelMapper modelMapper;

    @PostConstruct
    public void init() {
        modelMapper.addMappings(new PropertyMap<Inquiry, InquiryListDTO>() {
            @Override
            protected void configure() {
                map(source.getMember().getMemberNo(), destination.getMemberNo());
            }
        });
    }

    @Override
    public Integer register(InquiryListDTO inquiryListDTO) {
        Member member = memberRepository.findById(inquiryListDTO.getMemberNo())
                .orElseThrow(() -> new IllegalArgumentException("해당 회원을 찾을 수 없습니다: " + inquiryListDTO.getMemberNo()));

        Inquiry inquiry = modelMapper.map(inquiryListDTO, Inquiry.class);
        inquiry.setMember(member);

        Inquiry savedInquiry = inquiryRepository.save(inquiry);
        log.info("새로운 문의 등록: " + savedInquiry.getInquiryId());
        return savedInquiry.getInquiryId();
    }

    @Override
    public InquiryListDTO readOne(Integer inquiryId) {
        Optional<Inquiry> result = inquiryRepository.findById(inquiryId);
        Inquiry inquiry = result.orElseThrow(() -> new IllegalArgumentException("해당 문의를 찾을 수 없습니다: " + inquiryId));

        // Lazy 로딩 초기화
        inquiry.getMember().getMembershipType();

        if (inquiry.getIsDeleted()) {
            throw new IllegalArgumentException("삭제된 문의글입니다.");
        }

        return modelMapper.map(inquiry, InquiryListDTO.class);
    }

    @Override
    public void modify(InquiryListDTO inquiryListDTO) {
        Optional<Inquiry> result = inquiryRepository.findById(inquiryListDTO.getInquiryId());
        Inquiry inquiry = result.orElseThrow(() -> new IllegalArgumentException("해당 문의를 찾을 수 없습니다: " + inquiryListDTO.getInquiryId()));

        if (!inquiry.getMember().getMemberNo().equals(inquiryListDTO.getMemberNo())) {
            throw new IllegalArgumentException("문의 작성자만 수정할 수 있습니다.");
        }

        if (inquiry.getIsDeleted()) {
            throw new IllegalArgumentException("삭제된 문의글은 수정할 수 없습니다.");
        }

        inquiry.setTitle(inquiryListDTO.getTitle());
        inquiry.setContent(inquiryListDTO.getContent());

        log.info("문의 수정 완료: " + inquiry.getInquiryId());
    }

    @Override
    public void remove(Integer inquiryId) {
        Optional<Inquiry> result = inquiryRepository.findById(inquiryId);
        Inquiry inquiry = result.orElseThrow(() -> new IllegalArgumentException("해당 문의를 찾을 수 없습니다: " + inquiryId));

        if (inquiry.getIsDeleted()) {
            throw new IllegalArgumentException("이미 삭제된 문의글입니다.");
        }

        inquiry.setIsDeleted(true);
        inquiryRepository.save(inquiry);

        log.info("문의 삭제 완료 (논리적 삭제): " + inquiryId);
    }

    @Override
    public InquiryPageResponseDTO<InquiryListDTO> list(InquiryPageRequestDTO inquiryPageRequestDTO) {
        Pageable pageable = inquiryPageRequestDTO.getPageable();

        // 검색어가 없을 경우 처리
        if (inquiryPageRequestDTO.getSearchType() == null || inquiryPageRequestDTO.getSearchKeyword() == null
                || inquiryPageRequestDTO.getSearchType().trim().isEmpty() || inquiryPageRequestDTO.getSearchKeyword().trim().isEmpty()) {
            log.warn("검색어가 없거나 잘못된 검색 조건입니다. 전체 목록을 조회합니다.");
        }

        Page<Inquiry> result;

        if (inquiryPageRequestDTO.getSearchType() != null && inquiryPageRequestDTO.getSearchKeyword() != null
                && !inquiryPageRequestDTO.getSearchType().trim().isEmpty() && !inquiryPageRequestDTO.getSearchKeyword().trim().isEmpty()) {
            result = inquiryRepository.searchAll(
                    new String[]{inquiryPageRequestDTO.getSearchType()},
                    inquiryPageRequestDTO.getSearchKeyword(),
                    pageable
            );
            log.info("검색 결과: " + result.getTotalElements() + "개");
        } else {
            result = inquiryRepository.findByIsDeletedFalseOrderByInquiryIdDesc(pageable);
            log.info("전체 목록 (검색 조건 없음): " + result.getTotalElements() + "개");
        }

        List<InquiryListDTO> dtoList = result.getContent().stream()
                .map(inquiry -> {
                    InquiryListDTO dto = modelMapper.map(inquiry, InquiryListDTO.class);
                    int commentCount = inquiryCommentRepository.countByInquiryAndIsDeletedFalse(inquiry);
                    dto.setCommentCount(commentCount);
                    return dto;
                })
                .collect(Collectors.toList());

        return InquiryPageResponseDTO.<InquiryListDTO>withAll()
                .dtoList(dtoList)
                .totalCount((int) result.getTotalElements())
                .page(inquiryPageRequestDTO.getPage())
                .size(inquiryPageRequestDTO.getSize())
                .build();
    }

}