package com.ntt.language_center_management.dto.request;

import com.ntt.language_center_management.enums.CatalogStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LanguageRequest {
    private Integer id;
    @NotBlank
    @Size(max = 20)
    private String languageCode;
    @NotBlank
    @Size(max = 100)
    private String languageName;
    @Size(max = 500)
    private String description;
    @NotNull
    private CatalogStatus status = CatalogStatus.ACTIVE;
}
