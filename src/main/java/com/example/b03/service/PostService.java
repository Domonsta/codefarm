package com.example.b03.service;

import com.example.b03.dto.*;

import java.util.List;

public interface PostService {
    PostDTO createPost(PostDTO dto);
    void updatePost(PostDTO dto);
    void deletePost(Integer postId);
    PostDTO getPost(Integer postId);
    List<PostDTO> getPostsByCompany(Integer memberNo); // 기업 회원 전용

    List<PostDTO> getAllPosts(); // 모든 공고를 최신순으로 조회
    PostDTO getPostById(Integer postId);
    List<PostDTO> getPostsByCategoryId(Integer categoryId);
    PostPageResponseDTO<PostDTO> getPagedPosts(PostPageRequestDTO postPageRequestDTO);
    PostPageResponseDTO<PostDTO> search(PostPageRequestDTO requestDTO, Integer categoryId);
}


