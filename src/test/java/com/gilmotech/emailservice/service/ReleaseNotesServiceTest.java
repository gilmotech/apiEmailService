package com.gilmotech.emailservice.service;

import com.gilmotech.emailservice.dto.ReleaseNotesRequestDto;
import com.gilmotech.emailservice.model.AppCode;
import com.gilmotech.emailservice.model.MailConfiguration;
import com.gilmotech.emailservice.model.MailType;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReleaseNotesServiceTest {

    @Mock private JavaMailSender mailSender;
    @Mock private ConfigurationService configService;
    @Mock private TemplateService templateService;
    @InjectMocks private ReleaseNotesService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "token", "secret-token");
        ReflectionTestUtils.setField(service, "recipients", List.of("client@example.com"));
    }

    @Test
    void disabledWithoutTokenOrRecipient() {
        ReflectionTestUtils.setField(service, "token", "");
        assertFalse(service.isEnabled());
        assertFalse(service.isTokenValid(""));

        ReflectionTestUtils.setField(service, "token", "secret-token");
        ReflectionTestUtils.setField(service, "recipients", List.of());
        assertFalse(service.isEnabled());
    }

    @Test
    void tokenValidation() {
        assertTrue(service.isEnabled());
        assertTrue(service.isTokenValid("secret-token"));
        assertFalse(service.isTokenValid("wrong"));
        assertFalse(service.isTokenValid(null));
    }

    @Test
    void sendsToConfiguredRecipientOnly() throws Exception {
        MailConfiguration config = new MailConfiguration();
        config.setAppCode(AppCode.ASSURANTIS);
        config.setMailType(MailType.CONTACT_FORM);
        config.setFromAddress("contact@assurantis.be");
        config.setFromName("Assurantis");
        config.setReplyTo("contact@assurantis.be");
        when(configService.getConfiguration(AppCode.ASSURANTIS, MailType.CONTACT_FORM)).thenReturn(config);
        when(templateService.generateHtmlContent(eq(ReleaseNotesService.TEMPLATE), anyMap())).thenReturn("<html>ok</html>");
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        ReleaseNotesRequestDto request = new ReleaseNotesRequestDto();
        request.setTitle("Mise à jour de sécurité");
        request.setItems(List.of("Passage à Angular 22", "Renforcement de la sécurité des mails"));

        service.send(request);

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        assertEquals(1, sent.getRecipients(Message.RecipientType.TO).length);
        assertEquals("client@example.com", sent.getRecipients(Message.RecipientType.TO)[0].toString());
        assertTrue(sent.getSubject().contains("Mise à jour de sécurité"));
    }
}
