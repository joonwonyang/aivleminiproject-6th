import { API_PREFIX, apiFetch } from "./apiClient.js";

export const GOOGLE_LOGIN_URL = `${API_PREFIX}/oauth2/authorization/google`;

// 내 정보
export async function getMe() {
    const res = await apiFetch("/auth/me");
    if (res.status === 401) return null;
    if (!res.ok) throw new Error("로그인 정보를 불러오지 못했습니다.");
    return res.json();
}

// 로그아웃
export async function logout() {
    const res = await apiFetch("/auth/logout", { method: "POST" });
    if (!res.ok) throw new Error("로그아웃에 실패했습니다.");
}

// 임시(로그인 id, pw)
export async function login(loginId, password) {
    const res = await apiFetch("/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        credentials: "include",
        body: JSON.stringify({ loginId, password }),
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
        if (res.status === 401) throw new Error("아이디 또는 비밀번호가 맞지 않아요.");
        if (res.status === 400) throw new Error(data.message || "입력값을 다시 확인해 주세요.");
        throw new Error("로그인 중 문제가 생겼어요. 잠시 후 다시 시도해 주세요.");
    }
    return data;
}

// 아이디 중복 확인
export async function checkLoginId(loginId) {
  const res = await apiFetch(`/auth/check-login-id?loginId=${encodeURIComponent(loginId)}`);
  if (!res.ok) throw new Error("아이디를 확인하지 못했어요. 잠시 후 다시 시도해 주세요.");
  const data = await res.json();
  return data.available;
}

// 회원가입
export async function signup(loginId, password, username, agreements) {
  const res = await apiFetch("/auth/signup", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ loginId, password, username, ...agreements }),
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    if (res.status === 400 || res.status === 409) {
      throw new Error(data.message || "입력값을 다시 확인해 주세요.");
    }
    throw new Error("가입 중 문제가 생겼어요. 잠시 후 다시 시도해 주세요.");
  }
  return data;
}

async function failWith(res, fallback) {
  const data = await res.json().catch(() => ({}));
  if (res.status === 400) return new Error(data.message || fallback);
  if (res.status === 401) return new Error("로그인이 필요해요.");
  return new Error(fallback);
}

// 닉네임 변경
export async function changeNickname(username) {
  const res = await apiFetch("/members/me/nickname", {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username }),
  });
  if (!res.ok) throw await failWith(res, "닉네임을 바꾸지 못했어요.");
  return res.json();
}

// 비밀번호 변경
export async function changePassword(currentPassword, newPassword) {
  const res = await apiFetch("/members/me/password", {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ currentPassword, newPassword }),
  });
  if (!res.ok) throw await failWith(res, "비밀번호를 바꾸지 못했어요.");
}

// 회원 탈퇴 (일반: 비밀번호, 구글: 닉네임)
export async function withdraw(confirm) {
  const res = await apiFetch("/members/me", {
    method: "DELETE",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ confirm }),
  });
  if (!res.ok) throw await failWith(res, "탈퇴하지 못했어요.");
}

// 내가 등록한 책
export async function getMyBooks() {
  const res = await apiFetch("/books/mine");
  if (!res.ok) throw await failWith(res, "등록한 책을 불러오지 못했어요.");
  return res.json();
}

// 마이페이지 목록
export async function getMyList(url, page = 1) {
  const sep = url.includes("?") ? "&" : "?";
  const res = await apiFetch(`${url}${sep}page=${page}`);
  if (!res.ok) throw await failWith(res, "목록을 불러오지 못했어요.");
  const items = await res.json();
  return { items, total: Number(res.headers.get("X-Total-Count")) || items.length };
}
