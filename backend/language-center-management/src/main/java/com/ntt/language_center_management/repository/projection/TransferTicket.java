package com.ntt.language_center_management.repository.projection;

public record TransferTicket(
    long id, int owner, String status, long version, String note,
    int enrollment, int source, Integer target) {}
