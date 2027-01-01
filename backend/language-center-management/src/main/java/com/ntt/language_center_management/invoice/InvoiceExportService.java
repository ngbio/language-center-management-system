package com.ntt.language_center_management.invoice;

import com.ntt.language_center_management.service.BillingService;
import java.security.Principal;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

/** Creator: the shared export workflow obtains authorized data before creating a renderer. */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class InvoiceExportService {
  private final BillingService billingService;

  @Transactional(readOnly = true)
  public ExportedDocument export(Integer enrollmentId, Principal principal) {
    var invoice = billingService.getInvoice(enrollmentId, principal);
    return createRenderer().render(invoice);
  }

  protected abstract InvoiceRenderer createRenderer();
}
