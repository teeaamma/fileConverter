package com.course.krch.fileconverter.config;

import com.course.krch.fileconverter.exception.OutboxPublishException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic inTopic(@Value("${kafka.in-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(1).build();
    }

    @Bean
    public NewTopic outTopic(@Value("${kafka.out-topic}") String topic) {
        return TopicBuilder.name(topic).partitions(1).build();
    }

    @Bean
    public NewTopic outDltTopic(@Value("${kafka.in-topic}") String topic) {
        return TopicBuilder.name(topic + "-dlt").partitions(1).build();
    }

    @Bean
    public CommonErrorHandler errorHandler(KafkaTemplate<Object, Object> template) {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(template),
                new FixedBackOff(1000L, 3)
        );
        handler.addNotRetryableExceptions(
                OutboxPublishException.class
        );
        return handler;
    }
}
