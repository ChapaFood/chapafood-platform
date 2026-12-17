package com.restosuite.identidadusuarios.domain.port.out;

public interface EmailSenderPort {

    void sendLoginVerificationCode(
            String toEmail,
            String recipientName,
            String restaurantName,
            String verificationCode,
            long expiresInMinutes);
}
