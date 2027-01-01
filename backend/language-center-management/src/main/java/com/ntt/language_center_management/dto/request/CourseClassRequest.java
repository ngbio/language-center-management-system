package com.ntt.language_center_management.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CourseClassRequest {
  private Integer id;

  @NotBlank
  @Size(max = 30)
  private String classCode;

  @NotBlank
  @Size(max = 200)
  private String className;

  @NotNull private Date startDate;

  @NotNull private Date endDate;

  @Min(1)
  private int maxStudents;

  @NotNull
  @DecimalMin("0.0")
  private BigDecimal appliedTuitionFee;

  @NotNull private Integer courseId;

  private Integer teacherId;
}
