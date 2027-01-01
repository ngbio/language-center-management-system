package com.ntt.language_center_management.dto.request;

import com.ntt.language_center_management.enums.CatalogStatus;
import com.ntt.language_center_management.enums.PublicationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourseRequest {
  private Integer id;

  @NotBlank
  @Size(max = 30)
  private String courseCode;

  @NotBlank
  @Size(max = 200)
  private String courseName;

  @NotBlank
  @Size(max = 220)
  @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*", message = "chỉ gồm chữ thường, số và dấu gạch ngang")
  private String slug;

  @Size(max = 500)
  private String shortDescription;

  @Size(max = 1000)
  private String description;

  @Size(max = 500)
  private String thumbnailUrl;

  @Size(max = 500)
  private String bannerUrl;

  private String targetAudience;
  private String prerequisites;
  private String learningOutcomes;
  private String syllabusSummary;

  @Size(max = 500)
  private String certificateInfo;

  @NotNull
  @DecimalMin("0.0")
  private BigDecimal tuitionFee;

  @Min(1)
  private int totalSessions;

  @Min(1)
  private Integer durationHours;

  @NotNull private Integer levelId;

  @NotNull
  private CatalogStatus status = CatalogStatus.ACTIVE;

  @NotNull
  private PublicationStatus publicationStatus = PublicationStatus.DRAFT;

  private boolean featured;
}
