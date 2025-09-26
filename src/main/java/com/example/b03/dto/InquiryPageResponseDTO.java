package com.example.b03.dto;

import lombok.Builder;
import lombok.Data; // @Data 어노테이션 안에 @Getter가 포함되어 있어!

import java.util.List;

@Data
public class InquiryPageResponseDTO<E> {

    private List<E> dtoList;
    private int totalCount;
    private int page;
    private int size;

    private int startPage;
    private int endPage;

    private boolean prev;
    private boolean next;

    @Builder(builderMethodName = "withAll")
    public InquiryPageResponseDTO(List<E> dtoList, int totalCount, int page, int size) {
        this.dtoList = dtoList;
        this.totalCount = totalCount;
        this.page = page;
        this.size = size;

        this.endPage = (int)(Math.ceil(this.page / 10.0)) * 10;
        this.startPage = this.endPage - 9;

        int realEnd = (int)(Math.ceil(totalCount / (double)size));
        if (realEnd < this.endPage) {
            this.endPage = realEnd;
        }

        this.prev = this.startPage > 1;
        this.next = this.endPage < realEnd;

        if (totalCount == 0) {
            this.startPage = 1;
            this.endPage = 1;
            this.prev = false;
            this.next = false;
        }
    }
}