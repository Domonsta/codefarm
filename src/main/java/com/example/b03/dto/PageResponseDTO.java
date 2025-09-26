package com.example.b03.dto;

import lombok.*;

import java.util.List;

@Getter
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PageResponseDTO<E> {

    private int page;
    private int size;
    private int total;

    private String type;
    private String keyword;

    private int start;
    private int end;

    private boolean prev;
    private boolean next;

    private List<E> dtoList;

    public int getCurrentPage() {
        return page;
    }

    public int getTotalPage() {
        return (int) Math.ceil((double) total / size);
    }

    @Builder(builderMethodName = "withAll")
    public PageResponseDTO(PageRequestDTO pageRequestDTO, List<E> dtoList, int total) {
        this.page = pageRequestDTO.getPage() < 1 ? 1 : pageRequestDTO.getPage();
        this.size = pageRequestDTO.getSize();
        this.total = total;
        this.dtoList = dtoList;

        this.type = pageRequestDTO.getType();     // PageRequestDTO에서 type 설정
        this.keyword = pageRequestDTO.getKeyword(); // PageRequestDTO에서 keyword 설정

        this.end = (int) (Math.ceil(this.page / 20.0)) *10;
        this.start = this.end - 19;
        int last = (int) Math.ceil(total / (double) size);
        this.end = Math.min(end, last);
        this.prev = this.start > 1;
        this.next = total > this.end * this.size;
    }
}
