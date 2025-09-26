package com.example.b03.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@EqualsAndHashCode(callSuper = false)
@Entity
@Table(name = "members")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Member extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_no")
    private Integer memberNo;

    @Column(name = "id", nullable = false, unique = true, length = 50)
    private String loginId;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(nullable = false, length = 20)
    private String phone;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "membership_type", nullable = false)
    private MembershipType membershipType;


    // Member가 작성한 BoardPost
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude // <--- 이 부분을 추가하세요
    private List<BoardPost> boardPosts = new ArrayList<>();

    // Member가 작성한 BoardComment
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude // <--- 이 부분을 추가하세요
    private List<BoardComment> boardComments = new ArrayList<>();

    // Member가 작성한 Application (지원 정보)
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude // <--- 이 부분을 추가하세요
    private List<Application> applications = new ArrayList<>();

    // Member가 작성한 Inquiry
    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude // <--- 이 부분을 추가하세요
    private List<Inquiry> inquiries = new ArrayList<>();

    // Member가 작성한 InquiryComment (관리자인 경우)
    @OneToMany(mappedBy = "admin", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude // <--- 이 부분을 추가하세요
    private List<InquiryComment> inquiryCommentsAsAdmin = new ArrayList<>();

    // Member와 연결된 CompanyInfo
    @OneToOne(mappedBy = "member", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    private CompanyInfo companyInfo;

}