package com.example.b03.dto;

import lombok.*;

import java.util.List;

@Getter
@ToString
@Builder(builderMethodName = "withAll")
@NoArgsConstructor
@AllArgsConstructor
public class PostPageResponseDTO<E> {

    private int page;
    private int size;
    private int total;

    private int start;
    private int end;
    private boolean prev;
    private boolean next;

    private List<E> dtoList;

    public int getTotalPage() {
        return (int) Math.ceil((double) total / size);
    }

    public static <E> PostPageResponseDTOBuilder<E> withAll() {
        return new PostPageResponseDTOBuilder<E>() {
            @Override
            public PostPageResponseDTO<E> build() {
                PostPageResponseDTO<E> dto = super.build();
                int totalPage = dto.getTotalPage();

                int tempEnd = ((int) Math.ceil(dto.page / 10.0)) * 10;
                dto.start = tempEnd - 9;
                dto.end = Math.min(tempEnd, totalPage);
                dto.prev = dto.start > 1;
                dto.next = totalPage > dto.end;

                return dto;
            }
        };
    }

    public static <E> PostPageResponseDTO<E> from(PostPageRequestDTO requestDTO, List<E> dtoList, int total) {
        return PostPageResponseDTO.<E>withAll()
                .page(requestDTO.getPage())
                .size(requestDTO.getSize())
                .dtoList(dtoList)
                .total(total)
                .build();
    }

    public static class PostPageResponseDTOBuilder<E> {
        public PostPageResponseDTOBuilder<E> pageRequestDTO(PostPageRequestDTO requestDTO) {
            this.page = requestDTO.getPage();
            this.size = requestDTO.getSize();
            return this;
        }
    }
}

