package com.javaboard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class JavaboardApplication {

    public static void main(String[] args) {
        useIpv4Stack();
        SpringApplication.run(JavaboardApplication.class, args);
    }

    /**
     * Uses IPv4 sockets only, so the server accepts IPv4 connections and audit logs record client IPs
     * as IPv4 (e.g. 127.0.0.1 instead of 0:0:0:0:0:0:0:1). Must run before any socket is created.
     * An explicit {@code -Djava.net.preferIPv4Stack=false} on the command line still takes precedence.
     */
    static void useIpv4Stack() {
        if (System.getProperty("java.net.preferIPv4Stack") == null) {
            System.setProperty("java.net.preferIPv4Stack", "true");
        }
    }
}
