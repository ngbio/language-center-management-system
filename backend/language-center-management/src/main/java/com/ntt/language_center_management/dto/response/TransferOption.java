package com.ntt.language_center_management.dto.response;

import java.util.Date;
import java.util.List;
import java.util.Map;

public record TransferOption(int id, String code, String name, Date startDate, List<Map<String, Object>> schedule) {}
