package com.ntt.language_center_management.dto.request;

import com.ntt.language_center_management.enums.RoomStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoomRequest {
  private Integer id;

  @NotBlank
  @Size(max = 30)
  private String roomCode;

  @NotBlank
  @Size(max = 100)
  private String roomName;

  @Min(1)
  private int capacity;

  @Size(max = 255)
  private String location;

  @NotNull
  private RoomStatus status = RoomStatus.ACTIVE;
}
