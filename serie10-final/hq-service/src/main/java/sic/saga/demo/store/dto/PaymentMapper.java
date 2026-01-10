package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.Payment;

public class PaymentMapper {

    public static PaymentDTO toDTO(Payment payment) {
        return new PaymentDTO(
                payment.getSaleId(),
                payment.getAmount(),
                payment.getMethod(),
                payment.getProviderRef(),
                payment.getStatus(),
                payment.getCreatedAt()
        );
    }
}

