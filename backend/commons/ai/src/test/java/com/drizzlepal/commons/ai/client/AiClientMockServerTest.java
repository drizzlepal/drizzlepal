package com.drizzlepal.commons.ai.client;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import com.drizzlepal.commons.ai.adapter.AiAdapterRegistry;
import com.drizzlepal.commons.ai.adapter.OpenAiAdapter;
import com.drizzlepal.commons.ai.config.AiProperties;
import com.drizzlepal.commons.ai.config.ProviderProperties;
import com.drizzlepal.commons.ai.model.ChatChunk;
import com.drizzlepal.commons.ai.model.ChatMessage;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ChatRole;
import com.drizzlepal.commons.test.TestIo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AiClientMockServerTest {

    private HttpServer server;
    private int port;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        port = server.getAddress().getPort();
        server.start();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private AiClient buildClient(int statusCode, String body, String contentType) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        AiAdapterRegistry registry = new AiAdapterRegistry();
        registry.init(List.of(new OpenAiAdapter(mapper)), List.of("openai"));

        AiProperties props = new AiProperties();
        props.setDefaultProvider("openai");
        ProviderProperties openai = new ProviderProperties();
        openai.setName("openai");
        openai.setType("openai");
        openai.setBaseUrl("http://localhost:" + port);
        openai.setApiKey("sk-test");
        props.getProviders().put("openai", openai);

        server.createContext("/chat/completions", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(statusCode, body.getBytes(StandardCharsets.UTF_8).length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        });

        return new AiClient(registry, props, mapper);
    }

    @Test
    void chatSuccess200ReturnsParsedResponse() throws Exception {
        String body = "{\"id\":\"chatcmpl-1\",\"model\":\"gpt-4o\",\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"你好\",\"role\":\"assistant\"}}],\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":5,\"total_tokens\":15}}";
        AiClient client = buildClient(200, body, "application/json");

        ChatRequest request = new ChatRequest();
        request.setProvider("openai");
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "你好")));

        TestIo.input("statusCode", 200);
        ChatResponse resp = client.chat(request);
        TestIo.output("content", resp.getContent());
        assertEquals("你好", resp.getContent());
        assertEquals("stop", resp.getFinishReason());
        assertNotNull(resp.getUsage());
        assertEquals(15, resp.getUsage().getTotalTokens());
    }

    @Test
    void chatStatus400ThrowsRuntimeException() throws Exception {
        String body = "{\"error\":{\"message\":\"Bad request\"}}";
        AiClient client = buildClient(400, body, "application/json");

        ChatRequest request = new ChatRequest();
        request.setProvider("openai");
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));

        TestIo.input("statusCode", 400);
        assertThrows(RuntimeException.class, () -> client.chat(request));
    }

    @Test
    void chatStatus500ThrowsRuntimeException() throws Exception {
        String body = "Internal Server Error";
        AiClient client = buildClient(500, body, "text/plain");

        ChatRequest request = new ChatRequest();
        request.setProvider("openai");
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));

        TestIo.input("statusCode", 500);
        assertThrows(RuntimeException.class, () -> client.chat(request));
    }

    @Test
    void streamSuccessSSEDeliversChunks() throws Exception {
        String sseBody = "data: {\"id\":\"c1\",\"model\":\"gpt-4o\",\"choices\":[{\"delta\":{\"content\":\"Hello\"},\"finish_reason\":null}]}\n\n" +
                "data: {\"id\":\"c1\",\"model\":\"gpt-4o\",\"choices\":[{\"delta\":{\"content\":\" World\"},\"finish_reason\":\"stop\"}]}\n\n";

        AtomicReference<List<String>> deltas = new AtomicReference<>(null);
        CountDownLatch latch = new CountDownLatch(1);

        ObjectMapper mapper = new ObjectMapper();
        AiAdapterRegistry registry = new AiAdapterRegistry();
        registry.init(List.of(new OpenAiAdapter(mapper)), List.of("openai"));

        AiProperties props = new AiProperties();
        props.setDefaultProvider("openai");
        ProviderProperties openai = new ProviderProperties();
        openai.setName("openai");
        openai.setType("openai");
        openai.setBaseUrl("http://localhost:" + port);
        openai.setApiKey("sk-test");
        props.getProviders().put("openai", openai);

        server.createContext("/chat/completions", exchange -> {
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, sseBody.getBytes(StandardCharsets.UTF_8).length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(sseBody.getBytes(StandardCharsets.UTF_8));
            }
        });

        AiClient client = new AiClient(registry, props, mapper);
        ChatRequest request = new ChatRequest();
        request.setProvider("openai");
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));

        java.util.List<String> captured = new java.util.ArrayList<>();
        client.stream(request, new StreamListener() {
            @Override
            public void onChunk(String delta, ChatChunk chunk) {
                captured.add(delta);
            }

            @Override
            public void onComplete() {
                latch.countDown();
            }

            @Override
            public void onError(Throwable t) {
                fail("unexpected error: " + t.getMessage());
            }
        });

        assertTrue(latch.await(5, java.util.concurrent.TimeUnit.SECONDS));
        TestIo.input("stream", "sse");
        TestIo.output("deltas", captured.toString());
        assertEquals(2, captured.size());
        assertEquals("Hello", captured.get(0));
        assertEquals(" World", captured.get(1));
    }

    @Test
    void streamStatus400CallsListenerOnError() throws Exception {
        String body = "Bad Request";
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>(null);

        ObjectMapper mapper = new ObjectMapper();
        AiAdapterRegistry registry = new AiAdapterRegistry();
        registry.init(List.of(new OpenAiAdapter(mapper)), List.of("openai"));

        AiProperties props = new AiProperties();
        props.setDefaultProvider("openai");
        ProviderProperties openai = new ProviderProperties();
        openai.setName("openai");
        openai.setType("openai");
        openai.setBaseUrl("http://localhost:" + port);
        openai.setApiKey("sk-test");
        props.getProviders().put("openai", openai);

        server.createContext("/chat/completions", exchange -> {
            exchange.sendResponseHeaders(400, body.getBytes(StandardCharsets.UTF_8).length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        });

        AiClient client = new AiClient(registry, props, mapper);
        ChatRequest request = new ChatRequest();
        request.setProvider("openai");
        request.setModel("gpt-4o");
        request.setMessages(List.of(new ChatMessage(ChatRole.USER, "hi")));

        client.stream(request, new StreamListener() {
            @Override
            public void onChunk(String delta, ChatChunk chunk) {
            }

            @Override
            public void onComplete() {
            }

            @Override
            public void onError(Throwable t) {
                error.set(t);
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, java.util.concurrent.TimeUnit.SECONDS));
        TestIo.input("stream", "error400");
        TestIo.output("error", error.get() != null ? error.get().getClass().getSimpleName() : null);
        assertNotNull(error.get());
    }
}
