package com.gilmotech.emailservice.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class RateLimitingFilterTest {

    private RateLimitingFilter filter(int max) {
        RateLimitingFilter f = new RateLimitingFilter();
        ReflectionTestUtils.setField(f, "rateLimitEnabled", true);
        ReflectionTestUtils.setField(f, "maxRequestsPerHour", max);
        return f;
    }

    private MockHttpServletResponse call(RateLimitingFilter f, String uri, String ip) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", uri);
        req.addHeader("X-Forwarded-For", ip);
        MockHttpServletResponse res = new MockHttpServletResponse();
        f.doFilter(req, res, mock(FilterChain.class));
        return res;
    }

    @Test
    void returns429WithJsonBodyOnceLimitIsReached() throws Exception {
        RateLimitingFilter f = filter(3);
        for (int i = 0; i < 3; i++) {
            assertEquals(200, call(f, "/api/mail/send", "1.2.3.4").getStatus());
        }
        MockHttpServletResponse blocked = call(f, "/api/mail/send", "1.2.3.4");

        assertEquals(429, blocked.getStatus());
        String body = blocked.getContentAsString(StandardCharsets.UTF_8);
        assertTrue(body.contains("RATE_LIMIT_EXCEEDED"), "corps JSON attendu, reçu: " + body);
    }

    @Test
    void limitsAreIndependentPerIpAndOnlyForSendEndpoint() throws Exception {
        RateLimitingFilter f = filter(1);
        assertEquals(200, call(f, "/api/mail/send", "1.1.1.1").getStatus());
        assertEquals(429, call(f, "/api/mail/send", "1.1.1.1").getStatus());
        assertEquals(200, call(f, "/api/mail/send", "2.2.2.2").getStatus());
        assertEquals(200, call(f, "/api/mail/health", "1.1.1.1").getStatus());
    }
}
