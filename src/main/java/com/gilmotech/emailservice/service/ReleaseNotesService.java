package com.gilmotech.emailservice.service;

import com.gilmotech.emailservice.dto.ReleaseNotesRequestDto;
import com.gilmotech.emailservice.exception.MailSendingException;
import com.gilmotech.emailservice.model.AppCode;
import com.gilmotech.emailservice.model.MailConfiguration;
import com.gilmotech.emailservice.model.MailType;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Envoie au client un récapitulatif des changements après une mise à jour.
 * Désactivé tant que le jeton ET le(s) destinataire(s) ne sont pas configurés.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReleaseNotesService {

    static final String TEMPLATE = "email/assurantis/release_notes";

    private final JavaMailSender mailSender;
    private final ConfigurationService configService;
    private final TemplateService templateService;

    @Value("${app.release-notes.token:}")
    private String token;

    @Value("${app.release-notes.to:}")
    private List<String> recipients;

    public boolean isEnabled() {
        return token != null && !token.isBlank()
                && recipients != null && recipients.stream().anyMatch(r -> !r.isBlank());
    }

    /** Comparaison en temps constant du jeton fourni. */
    public boolean isTokenValid(String provided) {
        if (!isEnabled() || provided == null) {
            return false;
        }
        return MessageDigest.isEqual(
                token.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8));
    }

    public void send(ReleaseNotesRequestDto request) {
        MailConfiguration config = configService.getConfiguration(AppCode.ASSURANTIS, MailType.CONTACT_FORM);
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        Map<String, Object> variables = new HashMap<>();
        variables.put("title", request.getTitle());
        variables.put("version", request.getVersion());
        variables.put("date", date);
        variables.put("items", request.getItems());

        String html = templateService.generateHtmlContent(TEMPLATE, variables);
        String text = buildText(request, date);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(new InternetAddress(config.getFromAddress(), config.getFromName()));
            helper.setTo(recipients.stream().filter(r -> !r.isBlank()).toArray(String[]::new));
            helper.setReplyTo(config.getReplyTo() != null ? config.getReplyTo() : config.getFromAddress());
            helper.setSubject("Mise à jour du site Assurantis : " + request.getTitle());
            helper.setText(text, html);
            mailSender.send(message);
            log.info("Récapitulatif de mise à jour envoyé ({} changements)", request.getItems().size());
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Erreur lors de l'envoi du récapitulatif de mise à jour", e);
            throw new MailSendingException("RELEASE_SEND_FAILED", "Impossible d'envoyer le récapitulatif", e);
        }
    }

    private String buildText(ReleaseNotesRequestDto request, String date) {
        StringBuilder sb = new StringBuilder();
        sb.append("Mise à jour du site Assurantis du ").append(date).append("\n\n")
          .append(request.getTitle()).append("\n\n");
        request.getItems().forEach(item -> sb.append("- ").append(item).append("\n"));
        return sb.toString();
    }
}
