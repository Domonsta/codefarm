package com.example.b03.dto;

import com.example.b03.domain.CompanyJobCategory;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyJobCategoryDTO {
    private Integer memberNo;
    private Integer jobCategoryId;

    private String companyName;    // CompanyInfo에서
    private String jobCategoryName; // JobCategory에서

    public CompanyJobCategoryDTO fromEntity(CompanyJobCategory entity) {
        return CompanyJobCategoryDTO.builder()
                .memberNo(entity.getMemberNo())
                .jobCategoryId(entity.getJobCategoryId())
                .companyName(entity.getCompany() != null ? entity.getCompany().getCompanyName() : null)
                .jobCategoryName(entity.getJobCategory() != null ? entity.getJobCategory().getName() : null)
                .build();
    }
}
