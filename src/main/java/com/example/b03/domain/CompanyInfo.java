package com.example.b03.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "company_info")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyInfo extends BaseEntity {
    @Id
    @Column(name = "member_no")
    private Integer memberNo;

    @OneToOne
    @MapsId
    @JoinColumn(name = "member_no")
    private Member member;

    @Column(name = "company_name", nullable = false, length = 255)
    private String companyName;

    @Column(name = "founded_date")
    private LocalDate foundedDate;

    @Column(name = "employee_count")
    private Integer employeeCount;

    private Long revenue;

    @Column(name = "tech_stack", length = 255)
    private String techStack;

    @Column(length = 255)
        private String address;

    @Column(name = "homepage_url", length = 255)
    private String homepageUrl;

    @Lob
    private String description;

    @Column(name = "image_url", length = 255)
    private String imageUrl;

    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Post> posts = new ArrayList<>(); // Post import 필요

    @OneToMany(mappedBy = "company", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default // @Builder 사용 시 기본값 설정을 위해 추가
    private List<CompanyJobCategory> jobCategories = new ArrayList<>();

    // `jobCategories` 리스트에 `CompanyJobCategory`를 추가하는 헬퍼 메서드
    public void addJobCategory(JobCategory jobCategory) {
        CompanyJobCategory companyJobCategory = CompanyJobCategory.builder()
                .company(this)
                .jobCategory(jobCategory)
                .build();
        this.jobCategories.add(companyJobCategory);
    }

}