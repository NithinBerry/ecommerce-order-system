package com.nithin.ecommerce.kafka;

import com.nithin.ecommerce.dto.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventProducer {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    @Value("${app.kafka.topic.order-placed}")
    private String orderPlacedTopic;

    @Value("${app.kafka.topic.order-confirmed}")
    private String orderConfirmedTopic;

    @Value("${app.kafka.topic.order-shipped}")
    private String orderShippedTopic;

    public void publishOrderPlaced(OrderEvent event) {
        publish(orderPlacedTopic, event);
    }

    public void publishOrderConfirmed(OrderEvent event) {
        publish(orderConfirmedTopic, event);
    }

    public void publishOrderShipped(OrderEvent event) {
        publish(orderShippedTopic, event);
    }

    private void publish(String topic, OrderEvent event) {
        CompletableFuture<SendResult<String, OrderEvent>> future =
                kafkaTemplate.send(topic, String.valueOf(event.getOrderId()), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish event for order {} to topic {}: {}",
                        event.getOrderId(), topic, ex.getMessage());
            } else {
                log.info("Published event for order {} to topic {} [partition={}, offset={}]",
                        event.getOrderId(), topic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
