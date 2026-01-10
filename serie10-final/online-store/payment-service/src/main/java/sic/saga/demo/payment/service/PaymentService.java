/*
MIT License

Copyright (c) 2025, Nuno Datia, ISEL

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/
package sic.saga.demo.payment.service;

import sic.saga.demo.payment.entity.CreditCard;
import sic.saga.demo.payment.entity.Payment;
import sic.saga.demo.payment.exception.PaymentException;
import sic.saga.demo.payment.repository.CreditCardRepository;
import sic.saga.demo.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Month;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@Transactional
public class PaymentService {
    private Logger __logger = LoggerFactory.getLogger(getClass());

    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private CreditCardRepository creditCardRepository;

    /**
     * Helper methods
     */
    private BigDecimal sumAmount(List<Payment> payments) {
        Month currentMonth = ZonedDateTime.now().getMonth();

        BigDecimal total = payments.stream()
                .filter(payment -> isFromCurrentMonth(payment, currentMonth))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        __logger.debug("Total amount for current month: {}", total);
        return total;
    }

    /**
     * Check if payment is from the current month
     */
    private boolean isFromCurrentMonth(Payment payment, Month currentMonth) {
        boolean isCurrentMonth = payment.getCreatedAt().getMonth() == currentMonth;
        __logger.debug("Payment: {}, isCurrentMonth: {}", payment, isCurrentMonth);
        return isCurrentMonth;
    }

    /**
     * Issue a payment
     * This intends to represent an external payment service
     * Requirements:
     *   - The card plafond is equal or higher for current month expenses
     */
    public Payment createPayment(String cardNumber, BigDecimal amount, String issuer, String transaction) {
        CreditCard creditCard = findCreditCard(cardNumber);
        validatePlafond(creditCard, amount);
        return processPayment(creditCard, amount, issuer, transaction);
    }

    /**
     * Find credit card by number
     */
    private CreditCard findCreditCard(String cardNumber) {
        CreditCard creditCard = creditCardRepository.findByCardNumber(cardNumber);
        if (creditCard == null) {
            throw new PaymentException("Credit card not found: " + cardNumber);
        }
        return creditCard;
    }

    /**
     * Validate that credit card plafond is sufficient for the payment
     */
    private void validatePlafond(CreditCard creditCard, BigDecimal amount) {
        List<Payment> payments = paymentRepository.findByCreditCard(creditCard);
        BigDecimal totalThisMonth = sumAmount(payments);

        if (creditCard.getPlafond().compareTo(totalThisMonth.add(amount)) < 0) {
            throw new PaymentException("Credit card plafond exceeded for the current month");
        }
    }

    /**
     * Process and save the payment
     */
    private Payment processPayment(CreditCard creditCard, BigDecimal amount, String issuer, String transaction) {
        Payment payment = createPaymentEntity(creditCard, amount, issuer, transaction);
        payment = paymentRepository.save(payment);
        __logger.info("Payment created: {}", payment);
        return payment;
    }

    /**
     * Create payment entity with timestamps
     */
    private Payment createPaymentEntity(CreditCard creditCard, BigDecimal amount, String issuer, String transaction) {
        Payment payment = new Payment(creditCard, amount, issuer, transaction);
        ZonedDateTime now = ZonedDateTime.now();
        payment.setCreatedAt(now);
        payment.setUpdatedAt(now);
        return payment;
    }

    /**
     * Issue a refund
     */
    public Payment refundPayment(String cardNumber, BigDecimal amount, String issuer, String transaction) {
        CreditCard creditCard = findCreditCard(cardNumber);
        return processRefund(creditCard, amount, issuer, transaction);
    }

    /**
     * Process and save the refund
     */
    private Payment processRefund(CreditCard creditCard, BigDecimal amount, String issuer, String transaction) {
        Payment refund = createPaymentEntity(creditCard, amount.negate(), issuer, transaction);
        refund = paymentRepository.save(refund);
        __logger.info("Refund created: {}", refund);

        return refund;
    }

}
