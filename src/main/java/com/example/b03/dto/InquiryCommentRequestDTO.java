package com.example.b03.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class InquiryCommentRequestDTO {

    @NotNull(message = "문의 ID는 필수 입력 항목입니다.")
    private Integer inquiryId;

    @NotBlank(message = "답변 내용은 필수 입력 항목입니다.")
    @Size(max = 1000, message = "답변 내용은 최대 1000자까지 입력 가능합니다.")
    private String content;

    // commentId는 수정 시에만 사용
    private Integer commentId;
}