package com.applyforonce.tracker.ai;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uses the real SDK against a small local server that plays the Claude API. No key, no cost. */
class ClaudeJobMatcherTest {

    private static final String ANSWER = """
        {"score": %d, "summary": "Good fit.", "matchedSkills": ["Java"], "missingSkills": ["Kafka"], "suggestions": []}""";

    private HttpServer server;
    private ClaudeJobMatcher matcher;
    private int replyStatus = 200;
    private String replyBody;
    private String requestBody;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1/messages", exchange -> {
            requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] bytes = replyBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(replyStatus, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        matcher = new ClaudeJobMatcher(AnthropicOkHttpClient.builder()
            .apiKey("test-key")
            .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
            .maxRetries(0)
            .build(), "test-model");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendsBothTextsAndReadsTheTypedAnswer() {
        reply("end_turn", ANSWER.formatted(72));

        MatchResult result = matcher.match("My resume", "Java Developer", "Java and Kafka");

        assertThat(result.score()).isEqualTo(72);
        assertThat(result.missingSkills()).containsExactly("Kafka");
        assertThat(JsonPath.<String>read(requestBody, "$.model")).isEqualTo("test-model");
        assertThat(requestBody).contains("My resume", "Java and Kafka", "json_schema", "\"effort\":\"medium\"");
    }

    @Test
    void cutShortAnswerIsAnError() {
        reply("max_tokens", "{\"score\": 7");
        assertFailsWith(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void scoreOutsideTheRangeIsAnError() {
        reply("end_turn", ANSWER.formatted(720));
        assertFailsWith(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void rateLimitIsReportedAsBusy() {
        replyStatus = 429;
        replyBody = """
            {"type": "error", "error": {"type": "rate_limit_error", "message": "Slow down"}}""";
        assertFailsWith(HttpStatus.SERVICE_UNAVAILABLE);
    }

    private void assertFailsWith(HttpStatus status) {
        assertThatThrownBy(() -> matcher.match("resume", "title", "description"))
            .isInstanceOfSatisfying(JobMatcherException.class,
                ex -> assertThat(ex.getStatus()).isEqualTo(status));
    }

    private void reply(String stopReason, String text) {
        replyBody = """
            {"id": "msg_1", "type": "message", "role": "assistant", "model": "test-model",
             "content": [{"type": "text", "text": "%s", "citations": null}],
             "stop_reason": "%s", "stop_sequence": null,
             "usage": {"input_tokens": 1, "output_tokens": 1}}"""
            .formatted(text.replace("\"", "\\\""), stopReason);
    }
}
