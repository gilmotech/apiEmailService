package com.gilmotech.emailservice.integration;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.release-notes.token=test-token",
        "app.release-notes.to=client@example.com"
})
@AutoConfigureMockMvc
class ReleaseNotesEndpointTest {

    private static final String BODY =
            "{\"title\":\"Mise à jour\",\"items\":[\"Passage à Angular 22\",\"<b>Sécurité</b> des mails\"]}";

    @Autowired MockMvc mvc;
    @MockitoBean JavaMailSender mailSender;

    @Test
    void rejectsMissingOrWrongToken() throws Exception {
        mvc.perform(post("/api/mail/release-notes").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/mail/release-notes").header("X-Release-Token", "nope")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendsRenderedMailWithValidToken() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        mvc.perform(post("/api/mail/release-notes").header("X-Release-Token", "test-token")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        assertEquals("client@example.com", sent.getRecipients(Message.RecipientType.TO)[0].toString());
        sent.saveChanges();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        sent.writeTo(out);
        String raw = out.toString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(raw.contains("Angular 22"));
        assertTrue(raw.contains("&lt;b&gt;"), "la partie HTML doit échapper les balises des items");
    }

    @Test
    void validatesBody() throws Exception {
        mvc.perform(post("/api/mail/release-notes").header("X-Release-Token", "test-token")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\",\"items\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
