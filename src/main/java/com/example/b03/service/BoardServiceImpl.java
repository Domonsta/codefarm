package com.example.b03.service;

import com.example.b03.domain.BoardComment;
import com.example.b03.domain.BoardPost;
import com.example.b03.domain.Member;
import com.example.b03.dto.BoardPageRequestDTO;
import com.example.b03.dto.BoardPageResponseDTO;
import com.example.b03.dto.BoardPostDTO;
import com.example.b03.dto.MemberDTO;
import com.example.b03.repository.BoardCommentRepository;
import com.example.b03.repository.BoardPostRepository;
import com.example.b03.repository.MemberRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Log4j2
@RequiredArgsConstructor
@Transactional
public class BoardServiceImpl implements BoardService {

    private final ModelMapper modelMapper;
    private final BoardPostRepository boardPostRepository;
    private final MemberRepository memberRepository;
    private final BoardCommentRepository boardCommentRepository;

    // 작성자명과 댓글 수를 세팅하는 공통 메서드
    private BoardPostDTO convertToDTO(BoardPost boardPost) {
        BoardPostDTO dto = modelMapper.map(boardPost, BoardPostDTO.class);
        dto.setWriterName(boardPost.getMember() != null ? boardPost.getMember().getLoginId() : "Unknown");
        long commentCount = boardCommentRepository.countByBoardPost_PostId(boardPost.getPostId());
        dto.setCommentCount((int) commentCount);
        return dto;
    }

    @Override
    public Integer register(BoardPostDTO boardPostDTO, MemberDTO memberDTO) {
        if (memberDTO == null) {
            throw new IllegalStateException("로그인된 사용자만 게시글을 등록할 수 있습니다.");
        }
        if (boardPostDTO.getTitle() == null || boardPostDTO.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("제목을 입력하세요.");
        }
        if (boardPostDTO.getContent() == null || boardPostDTO.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("내용을 입력하세요.");
        }

        Member authorMember = memberRepository.findById(memberDTO.getMemberNo())
                .orElseThrow(() -> new IllegalStateException("게시글 작성자를 찾을 수 없습니다. (memberNo: " + memberDTO.getMemberNo() + ")"));

        BoardPost post = modelMapper.map(boardPostDTO, BoardPost.class);
        post.setMember(authorMember);

        Integer postId = boardPostRepository.save(post).getPostId();

        if (postId == null) {
            throw new IllegalStateException("게시글 등록에 실패했습니다.");
        }
        return postId;
    }

    @Override
    public BoardPostDTO readOne(Integer postId) {
        BoardPost boardPost = boardPostRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("게시글이 존재하지 않습니다."));

        return convertToDTO(boardPost);
    }

    @Override
    public Integer update(Integer postId, BoardPostDTO boardPostDTO, MemberDTO memberDTO) {
        BoardPost boardPost = boardPostRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("수정하려는 게시글이 존재하지 않습니다."));

        if (!boardPost.getMember().getMemberNo().equals(memberDTO.getMemberNo())) {
            throw new IllegalStateException("게시글을 수정할 권한이 없습니다.");
        }

        boardPost.changeTitle(boardPostDTO.getTitle());
        boardPost.changeContent(boardPostDTO.getContent());
        boardPost.setNotice(boardPostDTO.isNotice());

        boardPostRepository.save(boardPost);
        return postId;
    }

    @Override
    public void delete(Integer postId, MemberDTO memberDTO) {
        BoardPost boardPost = boardPostRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("삭제하려는 게시글이 존재하지 않습니다."));

        if (!boardPost.getMember().getMemberNo().equals(memberDTO.getMemberNo())
                && memberDTO.getMembershipTypeId() != 1) {
            throw new IllegalStateException("게시글을 삭제할 권한이 없습니다.");
        }

        List<BoardComment> comments = boardCommentRepository.findByBoardPost(boardPost);
        if (!comments.isEmpty()) {
            boardCommentRepository.deleteAll(comments);
            log.info("게시글 댓글 전체 삭제 완료. postId: {}", postId);
        }

        boardPostRepository.deleteById(postId);
        log.info("게시글 삭제 완료. postId: {}", postId);
    }

    @Override
    public BoardPageResponseDTO<BoardPostDTO> getList(BoardPageRequestDTO boardPageRequestDTO) {
        Pageable pageable = boardPageRequestDTO.getPageable(Sort.by(Sort.Order.desc("postId")));

        // 공지글은 전부 다 가져오기 (페이지와 상관없이)
        List<BoardPost> noticeList = boardPostRepository.findAllByNoticeTrue(Sort.by(Sort.Direction.DESC, "postId"));

        List<BoardPostDTO> noticeDTOs = noticeList.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        // 일반 게시글은 공지글 제외하고 페이징 처리
        Page<BoardPost> page = boardPostRepository.findAllByNoticeFalse(pageable);

        List<BoardPostDTO> postDTOs = page.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        // 공지글과 일반글 합치기 (공지글은 무조건 최상단)
        List<BoardPostDTO> combinedList = new ArrayList<>();
        combinedList.addAll(noticeDTOs);
        combinedList.addAll(postDTOs);

        return new BoardPageResponseDTO<>(page, combinedList, boardPageRequestDTO);
    }

    @Override
    public BoardPageResponseDTO<BoardPostDTO> searchAll(BoardPageRequestDTO boardPageRequestDTO) {
        Pageable pageable = boardPageRequestDTO.getPageable(Sort.by(Sort.Order.desc("postId")));

        Page<BoardPost> result = boardPostRepository.searchAll(
                boardPageRequestDTO.getType(),
                boardPageRequestDTO.getKeyword(),
                pageable
        );

        List<BoardPostDTO> dtoList = result.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());

        return new BoardPageResponseDTO<>(result, dtoList, boardPageRequestDTO);
    }
}