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

    /**
     * Envoie la confirmation une seule fois. La marque du fait traité est
     * écrite dans la même transaction que l'envoi : si celui-ci échoue, elle
     * est annulée et le message pourra être rejoué.
     *
     * @return {@code false} si le fait avait déjà été traité
     */
    @Transactional
    public boolean traiterConfirmation(UUID eventId, NotificationEmailDto notificationEmailDto) {
        if (!processedEventService.marquerTraite(eventId)) {
            return false;
        }
        envoyerEmail(notificationEmailDto);
        return true;
    }

    public void envoyerEmail(NotificationEmailDto notificationEmailDto) {
       // model de message
        SimpleMailMessage message=new SimpleMailMessage();
        message.setFrom("noreply@ecom.com");
        message.setTo(notificationEmailDto.destinataire());
        message.setText(notificationEmailDto.contenu());
        message.setSubject(notificationEmailDto.objet());
        mailSender.send(message);
    }
}
