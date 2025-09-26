package com.example.b03.dto;

import lombok.*;
import java.util.List;

@Getter // 모든 필드에 대한 getter 메서드를 자동 생성
@ToString // toString() 메서드를 자동 생성
@Builder // Lombok 빌더 패턴을 활성화 (builderMethodName은 from 메서드에서 사용)
@NoArgsConstructor // 기본 생성자를 자동 생성
@AllArgsConstructor // 모든 필드를 인자로 받는 생성자를 자동 생성
public class MemberPageResponseDTO<E> {

    // MemberPageRequestDTO로부터 전달받거나 페이지네이션 계산에 필요한 필드
    private int page;         // 현재 페이지 번호
    private int size;         // 페이지당 항목 수
    private int total;        // 총 항목 수 (전체 데이터 개수)

    // 검색 유형과 키워드를 유지하기 위한 필드 (MemberPageRequestDTO에서 받아옴)
    private String type;
    private String keyword;

    // 페이지네이션 계산 결과 필드들
    private int start;        // 현재 페이지 블록의 시작 페이지 번호
    private int end;          // 현재 페이지 블록의 끝 페이지 번호

    private boolean prev;     // 이전 페이지 블록 존재 여부
    private boolean next;     // 다음 페이지 블록 존재 여부

    private List<E> dtoList;  // 현재 페이지에 표시될 DTO 목록

    /**
     * 전체 페이지 수를 계산하여 반
     * @return 전체 페이지 수
     */
    public int getTotalPage() {
        // total이 0이거나 size가 0이면 0을 반환하여 나눗셈 오류 방지
        if (total == 0 || size == 0) {
            return 0;
        }
        return (int) Math.ceil((double) total / size);
    }

    /**
     * 팩토리 메서드: MemberPageRequestDTO, DTO 목록, 전체 항목 수를 받아
     * MemberPageResponseDTO를 생성하고 페이지네이션 정보를 계산
     *
     * @param requestDTO 페이지 요청 정보 (MemberPageRequestDTO여야 함)
     * @param dtoList 현재 페이지의 DTO 목록
     * @param total 전체 항목 수
     * @return MemberPageResponseDTO 객체
     */
    public static <E> MemberPageResponseDTO<E> from(MemberPageRequestDTO requestDTO, List<E> dtoList, int total) {
        // Lombok이 생성한 빌더를 사용하여 기본 필드를 설정
        MemberPageResponseDTO<E> responseDTO = MemberPageResponseDTO.<E>builder()
                .page(requestDTO.getPage())
                .size(requestDTO.getSize())
                .total(total)
                .dtoList(dtoList)
                // 검색 조건을 DTO에 포함시켜 페이지 전환 시에도 유지되도록
                .type(requestDTO.getType())
                .keyword(requestDTO.getKeyword())
                .build();

        // build() 호출 후, 페이지네이션 관련 필드들을 계산하여 설정
        responseDTO.calculatePaginationFields();
        return responseDTO;
    }

    /**
     * 페이지네이션 관련 필드(start, end, prev, next)를 계산하는 내부 메서드
     * 이 메서드는 `from` 팩토리 메서드에서 호출되어야 함
     */
    private void calculatePaginationFields() {
        int totalPage = getTotalPage(); // 총 페이지 수 계산

        // 페이지 블록 계산 로직 (10개씩)
        int tempEnd = (int) (Math.ceil(this.page / 10.0)) * 10;
        this.start = tempEnd - 9; // 시작 페이지는 끝 페이지 - 9
        this.end = Math.min(tempEnd, totalPage); // 계산된 끝 페이지와 실제 총 페이지 중 작은 값 선택

        this.prev = this.start > 1; // 시작 페이지가 1보다 크면 이전 페이지 블록 존재
        this.next = totalPage > this.end; // 총 페이지 수가 현재 끝 페이지보다 크면 다음 페이지 블록 존재
    }
}
