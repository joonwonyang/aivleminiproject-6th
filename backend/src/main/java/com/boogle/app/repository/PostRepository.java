package com.boogle.app.repository;

import com.boogle.app.entity.Post;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    @Override
    @EntityGraph(attributePaths = {"board", "member", "book"})
    Optional<Post> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Post p where p.id = :id")
    Optional<Post> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("update Post p set p.likeCount = p.likeCount + 1 where p.id = :id")
    int incrementLikeCount(@Param("id") Long id);

    @Modifying
    @Query("update Post p set p.likeCount = case when p.likeCount > 0 then p.likeCount - 1 else 0 end where p.id = :id")
    int decrementLikeCount(@Param("id") Long id);

    @Modifying
    @Query("update Post p set p.commentCount = p.commentCount + 1 where p.id = :id")
    int incrementCommentCount(@Param("id") Long id);

    @Modifying
    @Query("update Post p set p.commentCount = case when p.commentCount > 0 then p.commentCount - 1 else 0 end where p.id = :id")
    int decrementCommentCount(@Param("id") Long id);

    @EntityGraph(attributePaths = {"board", "member", "book"})
    @Query(value = "select p from Post p join p.member m left join p.book b where p.board.id = :boardId and p.hidden = false "
            + "and (:keyword = '' "
            + "or (:searchType = 'title' and p.title like concat('%', :keyword, '%') escape '\\') "
            + "or (:searchType = 'content' and p.contents like concat('%', :keyword, '%') escape '\\') "
            + "or (:searchType = 'author' and m.username like concat('%', :keyword, '%') escape '\\') "
            + "or (:searchType = 'book' and b.title like concat('%', :keyword, '%') escape '\\')) "
            + "order by p.notice desc, p.createdAt desc, p.id desc",
            countQuery = "select count(p) from Post p join p.member m left join p.book b where p.board.id = :boardId and p.hidden = false "
            + "and (:keyword = '' "
            + "or (:searchType = 'title' and p.title like concat('%', :keyword, '%') escape '\\') "
            + "or (:searchType = 'content' and p.contents like concat('%', :keyword, '%') escape '\\') "
            + "or (:searchType = 'author' and m.username like concat('%', :keyword, '%') escape '\\') "
            + "or (:searchType = 'book' and b.title like concat('%', :keyword, '%') escape '\\'))")
    Page<Post> search(@Param("boardId") Long boardId,
                      @Param("searchType") String searchType,
                      @Param("keyword") String keyword,
                      Pageable pageable);

    @EntityGraph(attributePaths = {"board", "member", "book"})
    @Query("select p from Post p where p.notice = false and p.hidden = false and p.board.active = true "
            + "and (p.likeCount + p.commentCount) > 0 "
            + "order by (p.likeCount + p.commentCount) desc, p.createdAt desc, p.id desc")
    List<Post> findPopular(Pageable pageable);

    @EntityGraph(attributePaths = {"board", "member", "book"})
    Page<Post> findByMemberIdAndHiddenFalseAndBoardActiveTrue(Long memberId, Pageable pageable);

    long countByMemberIdAndHiddenFalseAndBoardActiveTrue(Long memberId);

    // 마이페이지: 내가 좋아요한 글
    @EntityGraph(attributePaths = {"board", "member", "book"})
    @Query("select p from Post p join PostLike l on l.post = p "
            + "where l.member.id = :memberId order by l.createdAt desc, l.id desc")
    Page<Post> findLikedPosts(@Param("memberId") Long memberId, Pageable pageable);

    // 마이페이지: 내가 쓴 글
    @EntityGraph(attributePaths = {"board", "member", "book"})
    @Query("select p from Post p where p.member.id = :memberId order by p.createdAt desc, p.id desc")
    Page<Post> findMyPosts(@Param("memberId") Long memberId, Pageable pageable);
}
