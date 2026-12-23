package com.caretrack.springboot;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Topic: Spring Framework Basics
 * Sub-topics: IoC, DI, beans, annotations, Spring architecture
 * Reference: https://docs.spring.io/spring-framework/reference/core/beans.html
 * Duration: 2 Days
 */
public class SpringFrameworkBasics {

    // Abstraction injected into higher-level beans
    public interface GreetingChannel {
        String send(String recipient, String message);
    }

    @Component("emailChannel")
    @Primary
    public static class EmailChannel implements GreetingChannel {
        @Override
        public String send(String recipient, String message) {
            return "EMAIL -> " + recipient + ": " + message;
        }
    }

    @Component("smsChannel")
    public static class SmsChannel implements GreetingChannel {
        @Override
        public String send(String recipient, String message) {
            return "SMS -> " + recipient + ": " + message;
        }
    }

    // Consumer bean using constructor-based Dependency Injection (DI)
    @Component
    public static class RegistrationNotifier {
        private final GreetingChannel primaryChannel;
        private final GreetingChannel backupChannel;

        public RegistrationNotifier(
                GreetingChannel primaryChannel,
                @Qualifier("smsChannel") GreetingChannel backupChannel) {
            this.primaryChannel = primaryChannel;
            this.backupChannel = backupChannel;
        }

        public String notifyUser(String recipient, String message) {
            return primaryChannel.send(recipient, message) + " | backup: "
                    + backupChannel.send(recipient, message);
        }
    }

    // Explicit Java-based configuration defining beans for the IoC container
    @Configuration
    public static class AppBeansConfig {

        @Bean
        public GreetingChannel emailChannel() {
            return new EmailChannel();
        }

        @Bean
        public GreetingChannel smsChannel() {
            return new SmsChannel();
        }

        @Bean
        public RegistrationNotifier registrationNotifier(
                GreetingChannel emailChannel,
                @Qualifier("smsChannel") GreetingChannel smsChannel) {
            return new RegistrationNotifier(emailChannel, smsChannel);
        }
    }

    public static void main(String[] args) {
        // IoC container manages bean creation, wiring, and lifecycle
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(AppBeansConfig.class)) {
            RegistrationNotifier notifier = context.getBean(RegistrationNotifier.class);
            System.out.println(notifier.notifyUser("user-01", "Welcome to CareTrack"));
        }
    }
}
