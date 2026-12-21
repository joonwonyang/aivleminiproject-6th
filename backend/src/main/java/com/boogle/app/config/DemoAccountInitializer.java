package com.boogle.app.config;

import com.boogle.app.entity.Member;
import com.boogle.app.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// 서버 시작 시 체험용 계정 만들기
@Component
@ConditionalOnProperty(name = "app.demo-accounts", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DemoAccountInitializer implements CommandLineRunner {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        createIfMissing("user", "user1234", "체험회원", "USER");
        createIfMissing("admin", "admin1234", "관리자", "ADMIN");
    }

    private void createIfMissing(String loginId, String password, String username, String role) {
        if (memberRepository.existsByLoginIdIgnoreCase(loginId)) return;

        Member member = new Member();
        member.setLoginId(loginId);
        member.setPassword(passwordEncoder.encode(password));
        member.setUsername(username);
        member.setProvider("LOCAL");
        member.setRole(role);
        memberRepository.save(member);
    }
}
