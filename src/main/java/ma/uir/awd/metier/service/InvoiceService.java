package ma.uir.awd.metier.service;

import java.util.List;

public interface InvoiceService {

    Long generateInvoice(Long rentalId);

    Long getInvoiceIdForRental(Long rentalId);

    List<Long> getCustomerInvoiceIds(Long customerId);
}
