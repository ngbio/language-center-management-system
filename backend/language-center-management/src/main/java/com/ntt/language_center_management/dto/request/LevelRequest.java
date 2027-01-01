package com.ntt.language_center_management.dto.request;

import com.ntt.language_center_management.enums.CatalogStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LevelRequest {
  private Integer id;
  @NotNull private Integer languageId;

  @NotBlank
  @Size(max = 20)
  private String levelCode;

  @NotBlank
  @Size(max = 100)
  private String levelName;

  @Size(max = 500)
  private String description;

  @Min(1)
  private int displayOrder = 1;

  @NotNull
  private CatalogStatus status = CatalogStatus.ACTIVE;
}
