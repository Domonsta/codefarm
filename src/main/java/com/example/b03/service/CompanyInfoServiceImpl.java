package com.example.b03.service;

import com.example.b03.domain.CompanyInfo;
import com.example.b03.domain.Member;
import com.example.b03.dto.CompanyInfoDTO;
import com.example.b03.dto.PageRequestDTO;
import com.example.b03.dto.PageResponseDTO;
import com.example.b03.repository.CompanyInfoRepository;
import com.example.b03.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2; // Log4j2 임포트 추가
import org.springframework.beans.factory.annotation.Value; // Value 임포트 추가
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile; // MultipartFile 임포트 추가

import java.io.File; // File 임포트 추가
import java.nio.file.Files; // Files 임포트 추가
import java.nio.file.Path; // Path 임포트 추가
import java.nio.file.Paths; // Paths 임포트 추가
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID; // UUID 임포트 추가

@Service
@RequiredArgsConstructor
@Log4j2
public class CompanyInfoServiceImpl implements CompanyInfoService {

    private final CompanyInfoRepository companyInfoRepository;
    private final MemberRepository memberRepository;

    // application.properties 또는 application.yml에 설정된 업로드 경로를 주입
    @Value("${upload.path}")
    private String uploadPath;

    @Override
    @Transactional
    public CompanyInfoDTO register(CompanyInfoDTO dto) {
        Member member = memberRepository.findById(dto.getMemberNo())
                .orElseThrow(() -> new NoSuchElementException("Member not found"));
        if (member.getMembershipType() == null || member.getMembershipType().getTypeId() != 2) {
            throw new IllegalArgumentException("해당 회원은 기업회원이 아닙니다.");
        }

        CompanyInfo companyInfo = CompanyInfo.builder()
                .member(member)
                .companyName(dto.getCompanyName())
                .foundedDate(dto.getFoundedDate())
                .employeeCount(dto.getEmployeeCount())
                .revenue(dto.getRevenue())
                .techStack(dto.getTechStack())
                .homepageUrl(dto.getHomepageUrl())
                .description(dto.getDescription())
                .address(dto.getAddress())
                // register 시에는 imageUrl을 직접 설정하지 않고, updateCompanyLogo에서 별도로 처리
                .build();

        CompanyInfo saved = companyInfoRepository.save(companyInfo);
        return CompanyInfoDTO.fromEntity(saved);
    }

    @Override
    public CompanyInfoDTO getByMemberNo(Integer memberNo) {
        CompanyInfo companyInfo = companyInfoRepository.findByMember_MemberNo(memberNo)
                .orElseThrow(() -> new NoSuchElementException("CompanyInfo not found for memberNo: " + memberNo));

        // CompanyInfoDTO.fromEntity() 메서드에서 imageUrl을 포함하여 DTO를 생성하므로 별도 처리 필요 없음
        return CompanyInfoDTO.fromEntity(companyInfo);
    }

    @Override
    @Transactional
    public CompanyInfoDTO update(CompanyInfoDTO dto) {
        CompanyInfo existing = companyInfoRepository.findByMember_MemberNo(dto.getMemberNo())
                .orElseThrow(() -> new NoSuchElementException("CompanyInfo not found for memberNo: " + dto.getMemberNo()));

        // 기업회원 여부 확인
        if (existing.getMember().getMembershipType() == null ||
                existing.getMember().getMembershipType().getTypeId() != 2) {
            throw new IllegalArgumentException("해당 회원은 기업회원(MembershipType 2번)이 아닙니다.");
        }

        existing.setCompanyName(dto.getCompanyName());
        existing.setFoundedDate(dto.getFoundedDate());
        existing.setEmployeeCount(dto.getEmployeeCount());
        existing.setRevenue(dto.getRevenue());
        existing.setTechStack(dto.getTechStack());
        existing.setHomepageUrl(dto.getHomepageUrl());
        existing.setDescription(dto.getDescription());
        existing.setAddress(dto.getAddress());
        // imageUrl은 updateCompanyLogo 메서드에서만 수정되도록 여기서는 제외

        // Member 안의 address, phone 수정
        existing.getMember().setPhone(dto.getPhone());

        // 영속성 컨텍스트에 의해 변경 감지(Dirty Checking)가 되어 자동으로 업데이트

        return CompanyInfoDTO.fromEntity(existing);
    }

    @Override
    @Transactional
    public void delete(Integer memberNo) {
        CompanyInfo companyInfo = companyInfoRepository.findByMember_MemberNo(memberNo)
                .orElseThrow(() -> new NoSuchElementException("CompanyInfo not found for memberNo: " + memberNo));

        // 2번타입 기업회원과 1번 관리자 타입만 삭제가능
        Byte typeId = companyInfo.getMember().getMembershipType() != null
                ? companyInfo.getMember().getMembershipType().getTypeId()
                : null;

        if (typeId == null || !(typeId == 1 || typeId == 2)) {
            throw new IllegalArgumentException("삭제는 기업회원(2) 또는 관리자(1)만 가능합니다.");
        }

        // 이미지 파일도 함께 삭제
        if (companyInfo.getImageUrl() != null && !companyInfo.getImageUrl().isEmpty()) {
            try {
                // 저장된 URL에서 파일명만 추출 (예: /uploads/uuid-filename.jpg -> uuid-filename.jpg)
                String fileName = companyInfo.getImageUrl().substring(companyInfo.getImageUrl().lastIndexOf("/") + 1);
                Path filePath = Paths.get(uploadPath, fileName);
                if (Files.exists(filePath)) {
                    Files.delete(filePath);
                    log.info("기업 정보 삭제와 함께 로고 파일 삭제됨: " + filePath);
                }
            } catch (Exception e) {
                log.error("기업 로고 파일 삭제 실패 (memberNo: " + memberNo + "): " + e.getMessage());
                // 파일 삭제 실패는 기업 정보 삭제 자체를 막지 않도록 예외를 다시 던지지 않음
            }
        }

        companyInfoRepository.delete(companyInfo);
    }

    /**
     * 기업 로고 이미지를 업로드하고, CompanyInfo 엔티티의 imageUrl 필드를 업데이트
     * 기존 이미지가 있다면 새 이미지로 교체 시 이전 이미지를 삭제
     * @param memberNo 기업 회원 번호
     * @param imageFile 업로드할 이미지 파일 (MultipartFile)
     * @throws RuntimeException 파일 저장 또는 삭제 실패 시 발생
     */
    @Override
    @Transactional // 파일 시스템 작업도 포함되므로 트랜잭션 처리
    public void updateCompanyLogo(Integer memberNo, MultipartFile imageFile) {
        CompanyInfo companyInfo = companyInfoRepository.findByMember_MemberNo(memberNo)
                .orElseThrow(() -> new NoSuchElementException("기업 로고를 업데이트할 기업 정보를 찾을 수 없습니다. memberNo: " + memberNo));

        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                // 1. 기존 이미지 파일 삭제
                if (companyInfo.getImageUrl() != null && !companyInfo.getImageUrl().isEmpty()) {
                    String oldFileName = companyInfo.getImageUrl().substring(companyInfo.getImageUrl().lastIndexOf("/") + 1);
                    Path oldFilePath = Paths.get(uploadPath, oldFileName);
                    if (Files.exists(oldFilePath)) {
                        Files.delete(oldFilePath);
                        log.info("기존 로고 파일 삭제 완료: " + oldFilePath);
                    }
                }

                // 2. 새로운 이미지 파일 저장
                String originalFileName = imageFile.getOriginalFilename();
                String fileExtension = "";
                if (originalFileName != null && originalFileName.contains(".")) {
                    fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
                }
                String uuidFileName = UUID.randomUUID().toString() + fileExtension; // 중복 방지를 위한 고유한 파일명 생성

                Path uploadDir = Paths.get(uploadPath);
                // 업로드 디렉토리가 없으면 생성
                if (!Files.exists(uploadDir)) {
                    Files.createDirectories(uploadDir);
                    log.info("업로드 디렉토리 생성됨: " + uploadDir);
                }

                Path filePath = uploadDir.resolve(uuidFileName);
                imageFile.transferTo(filePath.toFile()); // 실제 파일 저장

                // 3. CompanyInfo 엔티티의 imageUrl 필드 업데이트
                companyInfo.setImageUrl("/uploads/" + uuidFileName); // 웹에서 접근 가능한 URL 형식으로 저장
                companyInfoRepository.save(companyInfo); // 변경된 엔티티 저장
                log.info("새로운 기업 로고 업데이트 완료. URL: " + companyInfo.getImageUrl());

            } catch (Exception e) {
                log.error("기업 로고 이미지 업로드 또는 기존 파일 삭제 실패: " + e.getMessage(), e);
                // 파일 업로드/삭제 실패 시 런타임 예외 발생
                throw new RuntimeException("기업 로고 이미지 처리 중 오류가 발생했습니다.", e);
            }
        } else {
            log.info("업로드할 이미지 파일이 없거나 비어 있습니다. (memberNo: " + memberNo + ")");
            //  파일이 없으면 아무것도 하지 않음
        }
    }


    @Override
    public PageResponseDTO<CompanyInfoDTO> getList(PageRequestDTO requestDTO) {
        Pageable pageable = requestDTO.getPageable("member.memberNo");
        Page<CompanyInfo> result = companyInfoRepository.findAll(pageable);

        List<CompanyInfoDTO> dtoList = result.getContent()
                .stream()
                .map(CompanyInfoDTO::fromEntity) // fromEntity 메서드에서 imageUrl 포함
                .toList();

        return PageResponseDTO.<CompanyInfoDTO>withAll()
                .pageRequestDTO(requestDTO)
                .dtoList(dtoList)
                .total((int) result.getTotalElements())
                .build();
    }

    @Override
    public PageResponseDTO<CompanyInfoDTO> search(PageRequestDTO pageRequestDTO) {
        // companyInfoRepository.search가 CompanyInfoDTO를 반환하는 것으로 가정
        // 이 메서드가 CompanyInfo 엔티티를 반환하고, CompanyInfoDTO로 변환하는 로직을 포함하는 경우,
        // fromEntity를 사용하여 imageUrl을 포함하도록 해야함
        // 현재는 companyInfoRepository.search가 DTO를 직접 반환한다고 가정
        return companyInfoRepository.search(pageRequestDTO);
    }
}