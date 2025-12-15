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
import sic.saga.demo.payment.repository.CustomerRepository;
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
    @Autowired
    private CustomerRepository customerRepository;

    /**
     Helper methods
     * */
    private BigDecimal sumAmount(List<Payment> payments) {
        BigDecimal ret = new BigDecimal(0);
        Month curMonth =  ZonedDateTime.now().getMonth();
        for (Payment p : payments)
        {
            __logger.debug("Payment: {}",p);
            if(p.getCreatedAt().getDayOfMonth()==curMonth.getValue())
                ret.add(p.getAmount());
        }
        __logger.debug("Ammount: {}",ret);
        return ret;
    }

    /*
    * Issue a payment
    * This intends to represent an external payment service
    * Requirements:
    *   - The card plafond is equal or higher for current month expenses
    * */
    public Payment createPayment(String cardNumber, BigDecimal amount, String issuer,String transaction ) {

        CreditCard creditCard = creditCardRepository.findByCardNumber(cardNumber);
        if (creditCard == null) {
            throw new PaymentException("Credit card not found: " + cardNumber);
        }

        List<Payment> payments = paymentRepository.findByCreditCard(creditCard);

        BigDecimal totalThisMonth = sumAmount(payments);

        if(creditCard.getPlafond().compareTo(totalThisMonth.add(amount)) < 0) {
            throw new PaymentException("Credit card plafond exceeded for the current month");
        }

        Payment payment = new Payment(creditCard, amount, issuer, transaction);

        payment.setCreatedAt(ZonedDateTime.now());
        payment.setUpdatedAt(ZonedDateTime.now());

        payment = paymentRepository.save(payment);

        __logger.info("Payment created: {}", payment);

        return payment;
    }

    public Payment refundPayment(String cardNumber, BigDecimal amount, String issuer, String transaction) {
        CreditCard creditCard = creditCardRepository.findByCardNumber(cardNumber);
        if (creditCard == null) {
            throw new PaymentException("Credit card not found: " + cardNumber);
        }

        Payment refund = new Payment(creditCard, amount.negate(), issuer, transaction);
        refund.setCreatedAt(ZonedDateTime.now());
        refund.setUpdatedAt(ZonedDateTime.now());

        refund = paymentRepository.save(refund);
        __logger.info("Refund created: {}", refund);

        return refund;
    }

}
