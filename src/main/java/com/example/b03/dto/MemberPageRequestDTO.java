package com.example.b03.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

@Builder
@Data
@AllArgsConstructor // 모든 필드를 인자로 받는 생성자를 자동 생성
@NoArgsConstructor // 기본 생성자를 자동 생성
public class MemberPageRequestDTO {

    @Builder.Default // Builder 패턴 사용 시 기본값을 설정합니다.
    private int page = 1; // 현재 페이지 번호 (기본값 1)

    @Builder.Default
    private int size = 10; // 페이지당 항목 수 (기본값 10)

    private String type; // 검색의 종류 (예: "n" for name, "t" for type, "tn" for type+name)

    private String keyword; // 검색어

    private Integer categoryId; // 카테고리 ID (추가 필드)


    /**
     * 검색 타입을 문자열 배열로 반환
     * 예: "tn" -> {"t", "n"}
     * @return 검색 타입 배열 또는 null (타입이 없거나 비어있는 경우)
     */
    public String[] getTypes(){
        if(type == null || type.isEmpty()){
            return null;
        }
        return type.split(""); // 각 문자를 분리하여 배열로 반환합니다.
    }

    /**
     * Spring Data JPA의 Pageable 객체를 생성하여 반환
     * 기본 정렬은 내림차순
     * @param props 정렬할 필드명들
     * @return Pageable 객체
     */
    public Pageable getPageable(String...props) {
        // 페이지 번호는 0부터 시작하므로 page - 1을 사용합니다.
        return PageRequest.of(this.page -1, this.size, Sort.by(props).descending());
    }

    private String link; // 페이지네이션 링크 생성을 위한 필드 (URL 쿼리 파라미터 문자열)

    /**
     * 현재 MemberPageRequestDTO의 상태를 기반으로 URL 쿼리 파라미터 문자열을 생성하여 반환
     * 이 링크는 검색 조건과 페이징 정보를 유지하는 데 사용
     * @return URL 쿼리 파라미터 문자열
     */
    public String getLink() {
        if(link == null){ // 링크가 아직 생성되지 않은 경우에만 생성
            StringBuilder builder = new StringBuilder();

            builder.append("page=").append(this.page);
            builder.append("&size=").append(this.size);

            if(type != null && !type.isEmpty()){ // type 필드가 null이 아니고 비어있지 않은 경우
                builder.append("&type=").append(type);
            }

            if(keyword != null){ // keyword 필드가 null이 아닌 경우
                try {
                    // 키워드에 특수문자가 포함될 수 있으므로 URL 인코딩을 수행
                    builder.append("&keyword=").append(URLEncoder.encode(keyword,"UTF-8"));
                } catch (UnsupportedEncodingException e) {
                    e.printStackTrace();
                }
            }

            if(categoryId != null){ // categoryId 필드가 null이 아닌 경우
                builder.append("&categoryId=").append(categoryId);
            }

            link = builder.toString(); // 생성된 링크 문자열을 저장
        }
        return link; // 저장된 링크 문자열을 반환
    }
}
