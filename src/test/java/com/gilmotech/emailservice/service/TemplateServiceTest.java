package com.gilmotech.emailservice.service;

import com.gilmotech.emailservice.dto.FileAttachmentDto;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TemplateServiceTest {

    private final TemplateService service = new TemplateService(null);

    @Test
    void textContentDoesNotDumpAttachments() {
        FileAttachmentDto file = new FileAttachmentDto();
        file.setFilename("photo.png");
        file.setContent("QUFBQUFBQUFBQUFBQUFB".repeat(50));
        file.setMimeType("image/png");

        Map<String, Object> vars = new LinkedHashMap<>();
        vars.put("name", "Jean");
        vars.put("reference", "SIN-20261230-1234");
        vars.put("hasAttachments", true);
        vars.put("attachmentCount", 1);
        vars.put("attachments", List.of(file));

        String text = service.generateTextContent(vars);

        assertTrue(text.contains("SIN-20261230-1234"));
        assertTrue(text.contains("Jean"));
        assertFalse(text.contains("QUFBQUFB"), "le contenu base64 ne doit pas être dans le texte");
        assertFalse(text.contains("Attachments"));
        assertFalse(text.contains("Nouveau message de contact"));
        assertTrue(text.length() < 200);
    }
}
