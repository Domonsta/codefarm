package com.example.b03.dto;

import lombok.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostPageRequestDTO {

    @Builder.Default
    private int page = 1;

    @Builder.Default
    private int size = 10;

    private String type;
    private String keyword;
    private Integer categoryId;

    private String link;

    public String[] getTypes() {
        if (type == null || type.trim().isEmpty()) {
            return null;
        }
        return type.split("");
    }

    public Pageable getPageable(String... props) {
        return PageRequest.of(this.page - 1, this.size, Sort.by(props).descending());
    }

    public String getLink() {
        if (this.link == null) {
            StringBuilder sb = new StringBuilder();
            sb.append("page=").append(this.page);
            sb.append("&size=").append(this.size);

            if (type != null && !type.isEmpty()) {
                sb.append("&type=").append(type);
            }

            if (keyword != null && !keyword.isEmpty()) {
                try {
                    sb.append("&keyword=").append(URLEncoder.encode(keyword, "UTF-8"));
                } catch (UnsupportedEncodingException e) {
                    sb.append("&keyword=").append(keyword); // fallback
                }
            }

            if (categoryId != null) {
                sb.append("&categoryId=").append(categoryId);
            }

            this.link = sb.toString();
        }

        return this.link;
    }
}

