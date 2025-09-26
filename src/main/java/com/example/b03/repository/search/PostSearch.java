package com.example.b03.repository.search;

import com.example.b03.dto.PostPageRequestDTO;
import com.example.b03.dto.PostPageResponseDTO;
import com.example.b03.dto.PostDTO;

public interface PostSearch {
    PostPageResponseDTO<PostDTO> search(PostPageRequestDTO requestDTO, Integer categoryId);
}
