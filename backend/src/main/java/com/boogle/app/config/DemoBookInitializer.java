package com.boogle.app.config;

import com.boogle.app.entity.Book;
import com.boogle.app.entity.BookLike;
import com.boogle.app.entity.BookRating;
import com.boogle.app.entity.Member;
import com.boogle.app.repository.BookLikeRepository;
import com.boogle.app.repository.BookRatingRepository;
import com.boogle.app.repository.BookRepository;
import com.boogle.app.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DemoBookInitializer {

    private static final int READER_COUNT = 50;

    private final MemberRepository memberRepository;
    private final BookRepository bookRepository;
    private final BookLikeRepository bookLikeRepository;
    private final BookRatingRepository bookRatingRepository;

    @Value("${app.demo-data:${DEMO_DATA:true}}")
    private boolean demoData;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void run() throws IOException {
        if (!demoData || bookRepository.count() > 0) return;
        Member owner = memberRepository.findByLoginId("admin").orElse(null);
        if (owner == null) return;

        List<Member> readers = createReaders();
        for (Object item : readBooks()) {
            Map<?, ?> data = (Map<?, ?>) item;
            Book book = new Book();
            book.setMember(owner);
            book.setTitle((String) data.get("title"));
            book.setAuthor((String) data.get("author"));
            book.setContents((String) data.get("contents"));
            book.setCategory((String) data.get("category"));
            book.setGenre((String) data.get("genre"));
            book.setImage(readCover((String) data.get("cover")));
            bookRepository.save(book);

            int likeCount = ((Number) data.get("likeCount")).intValue();
            for (int i = 0; i < likeCount; i++) {
                bookLikeRepository.save(new BookLike(book, readers.get(i)));
            }

            int ratingCount = ((Number) data.get("ratingCount")).intValue();
            double average = ((Number) data.get("rating")).doubleValue();
            int total = (int) Math.round(average * ratingCount);
            for (int i = 0; i < ratingCount; i++) {
                int score = total / ratingCount + (i < total % ratingCount ? 1 : 0);
                bookRatingRepository.save(new BookRating(book, readers.get(readers.size() - 1 - i), score));
            }

            book.setLikeCount(likeCount);
            book.setRatingCount(ratingCount);
            book.setRating(ratingCount == 0 ? 0.0 : (double) total / ratingCount);
        }
    }

    private List<Member> createReaders() {
        List<Member> readers = new ArrayList<>();
        for (int i = 1; i <= READER_COUNT; i++) {
            Member member = new Member();
            member.setUsername("독자" + i);
            member.setProvider("DEMO");
            readers.add(memberRepository.save(member));
        }
        return readers;
    }

    private List<Object> readBooks() throws IOException {
        try (InputStream in = new ClassPathResource("demo/books.json").getInputStream()) {
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return JsonParserFactory.getJsonParser().parseList(json);
        }
    }

    private byte[] readCover(String fileName) throws IOException {
        try (InputStream in = new ClassPathResource("demo/covers/" + fileName).getInputStream()) {
            return in.readAllBytes();
        }
    }
}
