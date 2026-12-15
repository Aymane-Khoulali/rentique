package ma.uir.awd.metier.service;

import java.util.List;

import ma.uir.awd.entity.Invoice;

public interface InvoiceService {

    Long generateInvoice(Long rentalId);

    Long getInvoiceIdForRental(Long rentalId);

    List<Long> getCustomerInvoiceIds(Long customerId);

    List<Invoice> getCustomerInvoices(Long customerId);
}
