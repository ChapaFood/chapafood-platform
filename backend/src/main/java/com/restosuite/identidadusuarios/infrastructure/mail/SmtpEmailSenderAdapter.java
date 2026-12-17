package com.restosuite.identidadusuarios.infrastructure.mail;

import com.restosuite.identidadusuarios.domain.port.out.EmailSenderPort;
import com.restosuite.shared.security.OtpProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SmtpEmailSenderAdapter implements EmailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSenderAdapter.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final OtpProperties otpProperties;

    public SmtpEmailSenderAdapter(ObjectProvider<JavaMailSender> mailSenderProvider, OtpProperties otpProperties) {
        this.mailSenderProvider = mailSenderProvider;
        this.otpProperties = otpProperties;
    }

    @Override
    public void sendLoginVerificationCode(
            String toEmail,
            String recipientName,
            String restaurantName,
            String verificationCode,
            long expiresInMinutes) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("No SMTP mail sender configured; verification email dispatch skipped");
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(otpProperties.fromEmail());
        message.setTo(toEmail);
        message.setSubject("ChapaFood — Código de verificación de acceso (" + restaurantName + ")");
        message.setText("""
                Hola %s,

                Tu código de verificación para ingresar a %s es:

                    %s

                Este código expira en %d minutos y es de un solo uso.
                Si no intentaste iniciar sesión, cambia tu contraseña o avisa al Gerente de tu local.
                """.formatted(recipientName, restaurantName, verificationCode, expiresInMinutes));
        mailSender.send(message);
    }
}
