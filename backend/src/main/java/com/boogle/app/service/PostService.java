package com.boogle.app.service;

import com.boogle.app.entity.Board;
import com.boogle.app.entity.Book;
import com.boogle.app.entity.Member;
import com.boogle.app.entity.Post;
import com.boogle.app.entity.PostImage;
import com.boogle.app.dto.PostRequest;
import com.boogle.app.dto.PostResponse;
import com.boogle.app.dto.PostUpdateRequest;
import com.boogle.app.exception.BadRequestException;
import com.boogle.app.exception.ForbiddenException;
import com.boogle.app.exception.NotFoundException;
import com.boogle.app.repository.BookRepository;
import com.boogle.app.repository.PostImageRepository;
import com.boogle.app.repository.PostRepository;
import com.boogle.app.repository.PostLikeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PostService {
    private static final List<String> SEARCH_TYPES = List.of("title", "content", "author", "book");

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;
    private final BoardService boardService;
    private final BookRepository bookRepository;
    private final NotificationService notificationService;
    private final PostImageRepository postImageRepository;

    private static final int MAX_IMAGES = 5;
    private static final int MAX_IMAGE_BYTES = 3 * 1024 * 1024;
    private static final Pattern DATA_URL = Pattern.compile("^data:(image/(?:jpeg|png|webp|gif));base64,(.+)$", Pattern.DOTALL);
    private static final Pattern IMAGE_URL = Pattern.compile(Pattern.quote(PostImage.URL_PREFIX) + "(\\d+)");

    @Transactional(readOnly = true)
    public Page<PostResponse> findPosts(String boardCode, Integer page, Integer size, String searchType, String keyword, Member login) {
        Board board = boardService.getBoardByCode(boardCode);
        if (!board.getActive() && (login == null || !login.isAdmin())) {
            throw new NotFoundException("게시판을 찾을 수 없어요.");
        }
        String type = (searchType != null && SEARCH_TYPES.contains(searchType)) ? searchType : "title";
        String word = (keyword == null || keyword.isBlank()) ? null : escapeLike(keyword.trim());
        int pageNumber = (page == null || page < 1) ? 0 : page - 1;
        int pageSize = (size == null || size < 1) ? 10 : Math.min(size, 50);

        Page<PostResponse> posts = postRepository.search(board.getId(), type, word, PageRequest.of(pageNumber, pageSize))
                .map(post -> new PostResponse(post, false));
        fillThumbnails(posts.getContent());
        return posts;
    }

    @Transactional(readOnly = true)
    public List<PostResponse> findPopular(Integer size) {
        int pageSize = (size == null || size < 1) ? 10 : Math.min(size, 50);
        List<PostResponse> posts = postRepository.findPopular(PageRequest.of(0, pageSize)).stream()
                .map(post -> new PostResponse(post, false))
                .toList();
        fillThumbnails(posts);
        return posts;
    }

    @Transactional(readOnly = true)
    public PostResponse findById(Long id, Member login) {
        Post post = getPost(id);
        if (!post.getBoard().getActive() && (login == null || !login.isAdmin())) {
            throw new NotFoundException("이야기를 찾을 수 없어요.");
        }
        if (post.getHidden() && (login == null || !login.isAdmin())) {
            throw new NotFoundException("신고가 접수되어 가려진 이야기예요.");
        }
        PostResponse response = new PostResponse(post, true);
        List<String> images = postImageRepository.findRefs(List.of(id)).stream()
                .map(ref -> PostImage.urlFor(ref.getImageId()))
                .toList();
        response.setImages(images);
        if (!images.isEmpty()) response.setImageUrl(images.get(0));
        response.setLiked(login != null && postLikeRepository.existsByPostIdAndMemberId(id, login.getId()));
        return response;
    }

    @Transactional
    public PostResponse create(PostRequest request, Member login) {
        Board board = boardService.getBoard(request.getBoardId());
        if (!board.getActive()) {
            throw new BadRequestException("지금은 글을 쓸 수 없는 게시판이에요.");
        }

        boolean notice = Boolean.TRUE.equals(request.getNotice());
        if (notice && !login.isAdmin()) {
            throw new ForbiddenException("알림말은 관리자만 작성할 수 있어요.");
        }
        if (board.getBookRequired() && request.getBookId() == null) {
            throw new BadRequestException("어떤 도서에 대한 글인지 선택해 주세요.");
        }

        Post post = new Post();
        post.setBoard(board);
        post.setMember(login);
        post.setNotice(notice);
        post.setTitle(request.getTitle().trim());
        post.setContents(request.getContent().trim());
        post.setCategory(textOrNull(request.getCategory()));
        if (request.getBookId() != null) {
            post.setBook(getBook(request.getBookId()));
        }
        Post saved = postRepository.save(post);
        if (request.getImages() != null) {
            syncImages(saved, request.getImages());
        }
        if (!notice) {
            notificationService.sendToFollowers(login, "NEW_POST",
                    login.getUsername() + "님이 새 이야기를 남겼어요. '" + NotificationService.shorten(saved.getTitle()) + "'",
                    "/club/story/" + saved.getId());
        }
        return new PostResponse(saved, true);
    }

    @Transactional
    public PostResponse update(Long id, PostUpdateRequest request, Member login) {
        Post post = getPost(id);
        AuthService.checkOwner(post.getMember(), login);
        if ((post.getNotice() || request.getNotice() != null) && !login.isAdmin()) {
            throw new ForbiddenException("알림말은 관리자만 수정할 수 있어요.");
        }

        if (request.getTitle() != null) {
            post.setTitle(request.getTitle().trim());
        }
        if (request.getContent() != null) {
            post.setContents(request.getContent().trim());
        }
        if (request.getCategory() != null) {
            post.setCategory(textOrNull(request.getCategory()));
        }
        if (request.getBookId() != null) {
            post.setBook(getBook(request.getBookId()));
        }
        if (request.getNotice() != null) {
            post.setNotice(request.getNotice());
        }
        if (request.getImages() != null) {
            syncImages(post, request.getImages());
        }

        postRepository.flush();
        return findById(id, login);
    }

    @Transactional
    public void delete(Long id, Member login) {
        Post post = getPost(id);
        AuthService.checkOwner(post.getMember(), login);
        postRepository.delete(post);
    }

    @Transactional(readOnly = true)
    public Page<PostResponse> findWriterPosts(Long memberId, Integer page, Integer size) {
        int pageNumber = (page == null || page < 1) ? 0 : page - 1;
        int pageSize = (size == null || size < 1) ? 10 : Math.min(size, 50);
        Page<PostResponse> posts = postRepository.findByMemberIdAndHiddenFalseAndBoardActiveTrue(memberId,
                        PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id")))
                .map(post -> new PostResponse(post, false));
        fillThumbnails(posts.getContent());
        return posts;
    }

    @Transactional(readOnly = true)
    public PostImage findImage(Long imageId, Member login) {
        PostImage image = postImageRepository.findById(imageId)
                .orElseThrow(() -> new NotFoundException("사진을 찾을 수 없어요."));
        Post post = image.getPost();
        boolean admin = login != null && login.isAdmin();
        if ((post.getHidden() || !post.getBoard().getActive()) && !admin) {
            throw new NotFoundException("사진을 찾을 수 없어요.");
        }
        return image;
    }

    private void fillThumbnails(List<PostResponse> posts) {
        if (posts.isEmpty()) return;
        Map<Long, Long> firstImage = new HashMap<>();
        for (PostImageRepository.ImageRef ref : postImageRepository.findRefs(posts.stream().map(PostResponse::getId).toList())) {
            firstImage.putIfAbsent(ref.getPostId(), ref.getImageId());
        }
        for (PostResponse post : posts) {
            Long imageId = firstImage.get(post.getId());
            if (imageId != null) post.setImageUrl(PostImage.urlFor(imageId));
        }
    }

    private void syncImages(Post post, List<String> items) {
        if (items.size() > MAX_IMAGES) {
            throw new BadRequestException("사진은 5장까지 올릴 수 있어요.");
        }
        Map<Long, PostImage> current = new HashMap<>();
        for (PostImage image : postImageRepository.findByPostIdOrdered(post.getId())) {
            current.put(image.getId(), image);
        }
        List<PostImage> result = new ArrayList<>();
        int order = 0;
        for (String item : items) {
            Matcher kept = IMAGE_URL.matcher(item == null ? "" : item.trim());
            if (kept.matches()) {
                PostImage image = current.remove(Long.valueOf(kept.group(1)));
                if (image == null) {
                    throw new BadRequestException("이 이야기의 사진이 아니에요.");
                }
                image.setSortOrder(order++);
                result.add(image);
                continue;
            }
            Matcher added = DATA_URL.matcher(item == null ? "" : item);
            if (!added.matches()) {
                throw new BadRequestException("사진 형식이 올바르지 않아요. JPG, PNG, WEBP, GIF만 올릴 수 있어요.");
            }
            byte[] data;
            try {
                data = Base64.getDecoder().decode(added.group(2));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("사진 데이터를 읽지 못했어요.");
            }
            if (data.length > MAX_IMAGE_BYTES) {
                throw new BadRequestException("사진 한 장은 3MB 이하로 올려 주세요.");
            }
            result.add(new PostImage(post, data, added.group(1), order++));
        }
        postImageRepository.deleteAll(current.values());
        postImageRepository.saveAll(result);
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private String textOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private Book getBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("도서를 찾을 수 없어요."));
    }

    @Transactional(readOnly = true)
    public Post getPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("이야기를 찾을 수 없어요."));
    }

    // 마이페이지: 내가 좋아요한 글
    @Transactional(readOnly = true)
    public Page<PostResponse> findMyLikedPosts(Long memberId, Pageable pageable) {
        return postRepository.findLikedPosts(memberId, pageable).map(post -> {
            PostResponse response = new PostResponse(post, false);
            response.setLiked(true);
            return response;
        });
    }

    // 마이페이지: 내가 쓴 글
    @Transactional(readOnly = true)
    public Page<PostResponse> findMyPosts(Long memberId, Pageable pageable) {
        return postRepository.findMyPosts(memberId, pageable)
                .map(post -> new PostResponse(post, false));
    }
}
