package com.ntt.language_center_management.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TextUtils {
  public static String trimToNull(String value) {
    return StringUtils.hasText(value) ? value.trim() : null;
  }
}
