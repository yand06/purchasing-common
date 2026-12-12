package com.laawe.purchasing.common.kafka.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import static com.laawe.purchasing.common.constant.CommonConstant.REQUEST_TOPIC;

/**
 * Binds the Kafka topic settings declared under the "request-topic" prefix.
 */
@Data
@ConfigurationProperties(prefix = REQUEST_TOPIC)
public class RequestTopicProperties {

    /**
     * The name of the Kafka topic used for publishing log creation events.
     * Maps to the property key: request-topic.create-log-topic
     */
    private String createLogTopic;
}
