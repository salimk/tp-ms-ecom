package com.ecom.notificationservice.service;

import com.ecom.notificationservice.dto.NotificationEmailDto;
import lombok.AllArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@AllArgsConstructor
public class NotificationService {

    private final JavaMailSender mailSender;
    private final ProcessedEventService processedEventService;

    /** Envoie la confirmation une seule fois, la marque étant écrite dans la même transaction. */
    @Transactional
    public boolean traiterConfirmation(UUID eventId, NotificationEmailDto notificationEmailDto) {
        if (!processedEventService.marquerTraite(eventId)) {
            return false;
        }
        envoyerEmail(notificationEmailDto);
        return true;
    }

    public void envoyerEmail(NotificationEmailDto notificationEmailDto) {
        // Construction du message.
        SimpleMailMessage message=new SimpleMailMessage();
        message.setFrom("noreply@ecom.com");
        message.setTo(notificationEmailDto.destinataire());
        message.setText(notificationEmailDto.contenu());
        message.setSubject(notificationEmailDto.objet());
        mailSender.send(message);
    }
}
