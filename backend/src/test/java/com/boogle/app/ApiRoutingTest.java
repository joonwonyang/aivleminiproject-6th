package com.boogle.app;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.ObjectMapper;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:apiRoutes;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "DEMO_DATA=false", "OPENAI_API_KEY=",
        "GOOGLE_CLIENT_ID=test-client", "GOOGLE_CLIENT_SECRET=test-secret",
        "APP_FRONTEND_URL=https://app.example.test"
})
class ApiRoutingTest {
    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper json;

    private final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

    @Test
    void apiPrefixAppliesExactlyOnce() throws Exception {
        assertThat(get("/api/health").body()).isEqualTo("DEMO_FAIL");
        get("/api/books?page=1&size=5");
        send("GET", "/books", null, 404);
        var cover = Map.of("title", "Book", "contents", "Sample book contents");
        send("POST", "/api/covers", cover, 401);
        send("POST", "/api/api/covers", cover, 404);
    }

    @Test
    void googleLoginUsesThePublicOriginAndPrefixedCallback() throws Exception {
        var login = send("GET", "/api/oauth2/authorization/google", null, 302);
        String location = login.headers().firstValue("Location").orElseThrow();
        assertThat(URLDecoder.decode(location, StandardCharsets.UTF_8))
                .contains("redirect_uri=https://app.example.test/api/login/oauth2/code/google");

        var failure = send("GET", "/api/login/oauth2/code/google?error=access_denied&state=invalid", null, 302);
        assertThat(failure.headers().firstValue("Location")).contains("https://app.example.test/?login=fail");
    }

    @Test
    void imageUrlsCanBeLoadedAndReusedWhenEditingAPost() throws Exception {
        send("POST", "/api/auth/signup", Map.of(
                "loginId", "reader", "password", "reader1234", "username", "Reader",
                "agreeTerms", true, "agreePrivacy", true, "agreeAge", true), 201);
        send("POST", "/api/auth/login", Map.of("loginId", "reader", "password", "reader1234"), 200);
        get("/api/auth/me");

        String image = "data:image/png;base64,YWJj";
        var book = send("POST", "/api/books", Map.of("title", "Book", "author", "Reader",
                "contents", "Sample book contents", "coverImageUrl", image), 201);
        String coverUrl = json.readTree(book.body()).get("coverImageUrl").asString();
        assertThat(coverUrl).startsWith("/api/books/").contains("/cover?v=");
        assertThat(get(coverUrl).body()).isEqualTo("abc");

        long boardId = json.readTree(get("/api/boards").body()).get(0).get("id").asLong();
        var post = send("POST", "/api/posts", Map.of("boardId", boardId, "title", "Post",
                "content", "Sample post", "images", List.of(image)), 201);
        String postPath = "/api/posts/" + json.readTree(post.body()).get("id").asLong();
        String photoUrl = json.readTree(get(postPath).body()).get("images").get(0).asString();
        assertThat(photoUrl).startsWith("/api/posts/images/");
        assertThat(get(photoUrl).body()).isEqualTo("abc");
        var edited = send("PATCH", postPath, Map.of("images", List.of(photoUrl)), 200);
        assertThat(json.readTree(edited.body()).get("imageUrl").asString()).isEqualTo(photoUrl);

        send("POST", "/api/auth/logout", null, 204);
        send("GET", "/api/auth/me", null, 401);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return send("GET", path, null, 200);
    }

    private HttpResponse<String> send(String method, String path, Object body, int expected) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s: %s", method, path, response.body()).isEqualTo(expected);
        return response;
    }
}
