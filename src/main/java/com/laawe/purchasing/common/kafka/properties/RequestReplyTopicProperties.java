package com.laawe.purchasing.common.kafka.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import static com.laawe.purchasing.common.constant.CommonConstant.REQUEST_REPLY_TOPIC;

/**
 * Binds the Kafka request-reply topic settings declared under the "request-reply-topic" prefix.
 */
@Data
@ConfigurationProperties(prefix = REQUEST_REPLY_TOPIC)
public class RequestReplyTopicProperties {

    /**
     * The name of the Kafka topic used for creating log entries in a request-reply pattern.
     * Maps to the property key: request-reply-topic.create-log-topic
     */
    private String createLogTopic;

    /**
     * Returns the configured topic names as an array for Kafka listener containers.
     *
     * @return the configured topics
     */
    public String[] getTopics() {
        return new String[]{
                createLogTopic
        };
    }
}
