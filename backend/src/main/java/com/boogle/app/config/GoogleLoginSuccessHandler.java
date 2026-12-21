package com.boogle.app.config;

import com.boogle.app.entity.Member;
import com.boogle.app.service.AuthService;
import com.boogle.app.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class GoogleLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final MemberService memberService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User google = (OAuth2User) authentication.getPrincipal();
        String googleId = google.getAttribute("sub");
        String email = google.getAttribute("email");
        String name = google.getAttribute("name");

        Member member = memberService.loginWithGoogle(googleId, email, name);

        // AuthService와 같은 세션 키
        request.getSession().setAttribute(AuthService.LOGIN_MEMBER_ID, member.getId());

        response.sendRedirect(frontendUrl + "/");
    }
}
