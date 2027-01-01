package com.ntt.language_center_management.repository.projection;

public record TransferNotice(long id, int owner, String status, String reason, String target) {}
