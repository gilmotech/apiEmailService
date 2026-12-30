package com.gilmotech.emailservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * Récapitulatif d'une mise à jour, envoyé au client après un déploiement.
 * Le destinataire n'est volontairement PAS dans la requête : il est fixé côté serveur.
 */
@Data
public class ReleaseNotesRequestDto {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 120, message = "Le titre ne doit pas dépasser 120 caractères")
    private String title;

    @Size(max = 40, message = "La version ne doit pas dépasser 40 caractères")
    private String version;

    @NotEmpty(message = "Au moins un changement est obligatoire")
    @Size(max = 20, message = "Maximum 20 changements")
    private List<@NotBlank @Size(max = 300, message = "Un changement ne doit pas dépasser 300 caractères") String> items;
}
