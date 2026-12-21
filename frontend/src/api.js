import { apiFetch } from "./apiClient.js";

const BOOKS_PATH = "/books";

// 아래 함수는 API 설계서 번호대로 채우기
// fetch는 404, 500에도 에러를 던지지 않으니 res.ok 확인 후 throw

// API-01 인기 도서 10권 (좋아요, 별점, 최신 등록순)
export async function getPopularBooks() {
  const res = await apiFetch(`${BOOKS_PATH}/popular`);
  if (!res.ok) {
    throw await readError(res, "인기 도서를 불러오지 못했습니다.");
  }
  return await res.json();
}

// API-02, 05, 06 최신 등록순 5권씩 (구분, 장르 조건), X-Total-Count로 전체 권수
export async function getLatestBooks(page, category, genre) {
  let url = `${BOOKS_PATH}?page=${page}&size=5`;
  if (category !== "") {
    url = url + `&category=${encodeURIComponent(category)}`;
  }
  if (genre !== "") {
    url = url + `&genre=${encodeURIComponent(genre)}`;
  }
  const res = await apiFetch(url);
  if (!res.ok) {
    throw await readError(res, "도서 목록을 불러오지 못했습니다.");
  }
  const books = await res.json();
  const total = Number(res.headers.get("X-Total-Count"));
  return { books: books, total: total };
}

// API-03, 04 제목 또는 저자 검색 (좋아요 많은 순)
export async function searchBooks(type, keyword, size = 100) {
  const field = type === "author" ? "author" : "title";
  const res = await apiFetch(`${BOOKS_PATH}/search?${field}=${encodeURIComponent(keyword)}&size=${size}`);
  if (!res.ok) {
    throw await readError(res, "검색하지 못했습니다.");
  }
  return await res.json();
}

// API-07 상세
export async function getBook(id) {
  const res = await apiFetch(`${BOOKS_PATH}/${id}`);
  if (!res.ok) {
    throw await readError(res, "도서 정보를 불러오지 못했습니다.");
  }
  return await res.json();
}

// API-08 등록 (로그인 필요)
export async function createBook(book) {
  const res = await apiFetch(BOOKS_PATH, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(book),
  });
  if (!res.ok) {
    throw await readError(res, "도서 등록에 실패했습니다.");
  }
  return await res.json();
}

// API-09 수정 (등록한 본인, 관리자), 바뀐 필드만 PATCH
export async function updateBook(id, changes) {
  const res = await apiFetch(`${BOOKS_PATH}/${id}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(changes),
  });
  if (!res.ok) {
    throw await readError(res, "도서 정보 수정에 실패했습니다.");
  }
  return await res.json();
}

// API-10 좋아요, 취소 (로그인 필요)
export async function likeBook(id, liked) {
  const res = await apiFetch(`${BOOKS_PATH}/${id}/likes`, { method: liked ? "POST" : "DELETE" });
  if (!res.ok) {
    throw await readError(res, "좋아요를 저장하지 못했습니다.");
  }
  return await res.json();
}

// 내 별점 등록·변경
export async function rateBook(id, rating) {
  const res = await apiFetch(`${BOOKS_PATH}/${id}/rating`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ rating }),
  });
  if (!res.ok) {
    throw await readError(res, "별점을 저장하지 못했습니다.");
  }
  return await res.json();
}

export async function removeBookRating(id) {
  const res = await apiFetch(`${BOOKS_PATH}/${id}/rating`, { method: "DELETE" });
  if (!res.ok) {
    throw await readError(res, "별점을 취소하지 못했습니다.");
  }
  return await res.json();
}

// API-11 삭제 (등록한 본인, 관리자)
export async function deleteBook(id) {
  const res = await apiFetch(`${BOOKS_PATH}/${id}`, { method: "DELETE" });
  if (!res.ok) {
    throw await readError(res, "도서 삭제에 실패했습니다.");
  }
}

export async function getBookReviews(bookId) {
  const res = await apiFetch(`${BOOKS_PATH}/${bookId}/reviews`);
  if (!res.ok) throw await readError(res, "리뷰를 불러오지 못했습니다.");
  return res.json();
}

export async function createBookReview(bookId, content) {
  const res = await apiFetch(`${BOOKS_PATH}/${bookId}/reviews`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ content }),
  });
  if (!res.ok) throw await readError(res, "리뷰를 등록하지 못했습니다.");
  return res.json();
}

export async function updateBookReview(reviewId, content) {
  const res = await apiFetch(`/reviews/${reviewId}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ content }),
  });
  if (!res.ok) throw await readError(res, "리뷰를 수정하지 못했습니다.");
  return res.json();
}

export async function deleteBookReview(reviewId) {
  const res = await apiFetch(`/reviews/${reviewId}`, { method: "DELETE" });
  if (!res.ok) throw await readError(res, "리뷰를 삭제하지 못했습니다.");
}

// API-13 표지 후보 2장 생성, Data URL 배열로 돌려주기
export async function generateCovers(book) {
  const { title, author, contents, category, genre } = book;
  const response = await apiFetch("/covers", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ title, author, contents, category, genre }),
  }).catch(() => {
    throw new Error("표지 생성 서버에 연결할 수 없습니다.");
  });

  if (!response.ok) {
    throw await readError(response, "표지를 생성하지 못했습니다.");
  }
  const data = await response.json().catch(() => null);
  if (!Array.isArray(data?.images) || data.images.length !== 2) {
    throw new Error("표지 후보 두 장을 받지 못했습니다.");
  }
  return data.images;
}

// 북적북적 게시판, 게시글 API (스프링 백엔드 8080)
// 서버가 보내 준 message가 있으면 그 문구를 에러로 던진다
async function readError(res, fallbackMessage) {
  const data = await res.json().catch(() => null);
  return new Error(data?.message || fallbackMessage);
}

// BOARD-01 게시판 목록
export async function getBoards() {
  const res = await apiFetch("/boards");
  if (!res.ok) {
    throw await readError(res, "게시판 목록을 불러오지 못했습니다.");
  }
  return await res.json();
}

// BOARD-02 게시판 추가 (관리자)
export async function createBoard(board) {
  const res = await apiFetch("/boards", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(board),
  });
  if (!res.ok) {
    throw await readError(res, "게시판을 만들지 못했습니다.");
  }
  return await res.json();
}

// BOARD-03 게시판 수정, 숨김 (관리자)
export async function updateBoard(id, changes) {
  const res = await apiFetch(`/boards/${id}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(changes),
  });
  if (!res.ok) {
    throw await readError(res, "게시판을 바꾸지 못했습니다.");
  }
  return await res.json();
}

// POST-01 이야기 목록 (알림말 먼저, 최신순), X-Total-Count로 전체 수
export async function getPosts(boardCode, page, searchType, keyword) {
  let url = `/posts?board=${boardCode}&page=${page}&size=10`;
  if (keyword) {
    url = url + `&searchType=${searchType}&keyword=${encodeURIComponent(keyword)}`;
  }
  const res = await apiFetch(url);
  if (!res.ok) {
    throw await readError(res, "이야기를 불러오지 못했습니다.");
  }
  const posts = await res.json();
  const total = Number(res.headers.get("X-Total-Count"));
  return { posts: posts, total: total };
}

// POST-02 북적이는 이야기
export async function getPopularPosts() {
  const res = await apiFetch("/posts/popular?size=10");
  if (!res.ok) {
    throw await readError(res, "북적이는 이야기를 불러오지 못했습니다.");
  }
  return await res.json();
}

// POST-03 이야기 상세
export async function getPost(id) {
  const res = await apiFetch(`/posts/${id}`);
  if (!res.ok) {
    throw await readError(res, "이야기를 불러오지 못했습니다.");
  }
  return await res.json();
}

// CMT-01 이야기 덧글 목록
export async function getPostComments(postId) {
  const res = await apiFetch(`/posts/${postId}/comments`);
  if (!res.ok) {
    throw await readError(res, "덧글을 불러오지 못했습니다.");
  }
  return await res.json();
}

// CMT-02 이야기 덧글 작성
export async function createPostComment(postId, content) {
  const res = await apiFetch(`/posts/${postId}/comments`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ content }),
  });
  if (!res.ok) {
    throw await readError(res, "덧글을 저장하지 못했습니다.");
  }
  return await res.json();
}

export async function updatePostComment(id, content) {
  const res = await apiFetch(`/comments/${id}`, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ content }),
  });
  if (!res.ok) throw await readError(res, '댓글을 수정하지 못했습니다.');
  return await res.json();
}

export async function deletePostComment(id) {
  const res = await apiFetch(`/comments/${id}`, { method: 'DELETE' });
  if (!res.ok) throw await readError(res, '댓글을 삭제하지 못했습니다.');
}

// POST-07, POST-08 이야기 좋아요와 취소
export async function likePost(id, liked) {
  const res = await apiFetch(`/posts/${id}/likes`, { method: liked ? "POST" : "DELETE" });
  if (!res.ok) {
    throw await readError(res, "이야기 좋아요를 저장하지 못했습니다.");
  }
  return await res.json();
}

// POST-04 이야기 남기기
export async function createPost(post) {
  const res = await apiFetch("/posts", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(post),
  });
  if (!res.ok) {
    throw await readError(res, "이야기를 저장하지 못했습니다.");
  }
  return await res.json();
}

// POST-05 이야기 고치기
export async function updatePost(id, changes) {
  const res = await apiFetch(`/posts/${id}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(changes),
  });
  if (!res.ok) {
    throw await readError(res, "이야기를 고치지 못했습니다.");
  }
  return await res.json();
}

// POST-06 이야기 지우기
export async function deletePost(id) {
  const res = await apiFetch(`/posts/${id}`, { method: "DELETE" });
  if (!res.ok) {
    throw await readError(res, "이야기를 지우지 못했습니다.");
  }
}

// 작가 홈
export async function getWriter(id) {
  const res = await apiFetch(`/writers/${id}`);
  if (!res.ok) {
    throw await readError(res, "독자 정보를 불러오지 못했습니다.");
  }
  return await res.json();
}

export async function getWriterBooks(id, page = 1, size = 12) {
  const res = await apiFetch(`/writers/${id}/books?page=${page}&size=${size}`);
  if (!res.ok) {
    throw await readError(res, "꽂은 책을 불러오지 못했습니다.");
  }
  return { books: await res.json(), total: Number(res.headers.get("X-Total-Count")) };
}

export async function getWriterPosts(id, page = 1, size = 10) {
  const res = await apiFetch(`/writers/${id}/posts?page=${page}&size=${size}`);
  if (!res.ok) {
    throw await readError(res, "남긴 이야기를 불러오지 못했습니다.");
  }
  return { posts: await res.json(), total: Number(res.headers.get("X-Total-Count")) };
}

// 구독, 구독 취소
export async function followWriter(id, following) {
  const res = await apiFetch(`/writers/${id}/follow`, { method: following ? "POST" : "DELETE" });
  if (!res.ok) {
    throw await readError(res, following ? "구독하지 못했습니다." : "구독을 취소하지 못했습니다.");
  }
  return await res.json();
}

// 알림
export async function getNotifications() {
  const res = await apiFetch("/notifications");
  if (!res.ok) {
    throw await readError(res, "알림을 불러오지 못했습니다.");
  }
  return await res.json();
}

export async function getUnreadCount() {
  const res = await apiFetch("/notifications/unread-count");
  if (!res.ok) {
    throw await readError(res, "알림 수를 불러오지 못했습니다.");
  }
  const data = await res.json();
  return data.count;
}

export async function readNotification(id) {
  const res = await apiFetch(`/notifications/${id}/read`, { method: "PATCH" });
  if (!res.ok) {
    throw await readError(res, "알림을 읽음으로 바꾸지 못했습니다.");
  }
}

export async function readAllNotifications() {
  const res = await apiFetch("/notifications/read-all", { method: "PATCH" });
  if (!res.ok) {
    throw await readError(res, "알림을 읽음으로 바꾸지 못했습니다.");
  }
}

// 이야기 신고
export async function reportPost(postId, reason, detail) {
  const res = await apiFetch(`/posts/${postId}/reports`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reason, detail }),
  });
  if (!res.ok) {
    throw await readError(res, "신고하지 못했습니다.");
  }
}

// 신고 관리 (관리자)
export async function getReports() {
  const res = await apiFetch("/reports");
  if (!res.ok) {
    throw await readError(res, "신고 목록을 불러오지 못했습니다.");
  }
  return await res.json();
}

export async function setPostHidden(postId, hidden) {
  const res = await apiFetch(`/reports/${postId}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ hidden }),
  });
  if (!res.ok) {
    throw await readError(res, "숨김 상태를 바꾸지 못했습니다.");
  }
}

export async function dismissReports(postId) {
  const res = await apiFetch(`/reports/${postId}`, { method: "DELETE" });
  if (!res.ok) {
    throw await readError(res, "신고를 정리하지 못했습니다.");
  }
}

// 추천
export async function getSimilarBooks(bookId, size = 4) {
  const res = await apiFetch(`/books/${bookId}/recommendations?size=${size}`);
  if (!res.ok) {
    throw await readError(res, "추천 도서를 불러오지 못했습니다.");
  }
  return await res.json();
}

export async function getRecommendedBooks(size = 5) {
  const res = await apiFetch(`/books/recommended?size=${size}`);
  if (!res.ok) {
    throw await readError(res, "추천 도서를 불러오지 못했습니다.");
  }
  return await res.json();
}

export async function getFollowingBooks(size = 5) {
  const res = await apiFetch(`/books/following?size=${size}`);
  if (!res.ok) {
    throw await readError(res, "구독한 독자의 책을 불러오지 못했습니다.");
  }
  return await res.json();
}
