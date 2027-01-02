package com.ntt.language_center_management.repository;

import jakarta.persistence.Tuple;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class JpaRows {
  private JpaRows() {}

  // Callers reverse message pages and add staff-only fields to individual rows.
  static List<Map<String, Object>> list(TypedQuery<Tuple> query) {
    List<Map<String, Object>> rows = new ArrayList<>();
    for (var tuple : query.getResultList()) {
      var row = new LinkedHashMap<String, Object>();
      for (var field : tuple.getElements()) {
        row.put(field.getAlias(), tuple.get(field));
      }
      rows.add(row);
    }
    return rows;
  }
}
