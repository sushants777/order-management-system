package com.oms.payment.service;

import com.oms.payment.event.OrderPlacedEvent;
import com.oms.payment.event.PaymentCompletedEvent;
import com.oms.payment.event.PaymentFailedEvent;
import com.oms.payment.model.Payment;
import com.oms.payment.model.Payment.PaymentStatus;
import com.oms.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    /**
     * Listens to order-placed topic and processes payment.
     * In production: integrate with Stripe / Razorpay / PayPal here.
     */
    @KafkaListener(
        topics = "order-placed",
        groupId = "payment-service-group",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void processPayment(OrderPlacedEvent event) {
        log.info("Received OrderPlacedEvent for order: {}", event.getOrderNumber());

        try {
            // Simulate payment processing (replace with real payment gateway)
            boolean paymentSuccess = simulatePaymentGateway(event);

            Payment payment = Payment.builder()
                .orderNumber(event.getOrderNumber())
                .customerId(event.getCustomerId())
                .amount(event.getTotalAmount())
                .status(paymentSuccess ? PaymentStatus.COMPLETED : PaymentStatus.FAILED)
                .transactionId(UUID.randomUUID().toString())
                .build();

            paymentRepository.save(payment);
            log.info("Payment {} for order: {}", payment.getStatus(), event.getOrderNumber());

            if (paymentSuccess) {

                PaymentCompletedEvent completedEvent =
                        PaymentCompletedEvent.builder()
                                .orderNumber(event.getOrderNumber())
                                .status(payment.getStatus().name())
                                .build();

                kafkaTemplate.send(
                        "payment-completed",
                        event.getOrderNumber(),
                        completedEvent
                );

                log.info("📤 Sent PaymentCompletedEvent for order: {}",
                        event.getOrderNumber());

            } else {

                PaymentFailedEvent failedEvent =
                        PaymentFailedEvent.builder()
                                .orderNumber(event.getOrderNumber())
                                .status(payment.getStatus().name())
                                .build();

                kafkaTemplate.send(
                        "payment-failed",
                        event.getOrderNumber(),
                        failedEvent
                );

                log.info("📤 Sent PaymentFailedEvent for order: {}",
                        event.getOrderNumber());
            }

        } catch (Exception ex) {
            log.error("Payment processing failed for order: {}", event.getOrderNumber(), ex);
        }
    }

    private boolean simulatePaymentGateway(OrderPlacedEvent event) {
        // Simulate 95% success rate; replace with real gateway call
        return Math.random() > 0.05;
        //return false ;
    }
}
