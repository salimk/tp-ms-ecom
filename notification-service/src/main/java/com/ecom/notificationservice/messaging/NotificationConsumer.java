package com.ecom.notificationservice.messaging;

import com.ecom.contratevent.commande.CommandeConfirmeeEvent;
import com.ecom.contratevent.commun.CommandePayload;
import com.ecom.notificationservice.dto.NotificationEmailDto;
import com.ecom.notificationservice.service.NotificationService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Slf4j
@Service
public class NotificationConsumer {

    private final NotificationService notificationService;
    private final Validator validator;

    public NotificationConsumer(NotificationService notificationService, Validator validator) {
        this.notificationService = notificationService;
        this.validator = validator;
    }

    @KafkaListener(topics = "${app.kafka.topic.commande-confirmee}")
    public void recevoir(@Payload CommandeConfirmeeEvent event) {

        log.info("[Kafka] Commande confirmée reçue : eventId={} commandeId={}",
                event.eventId(), event.commande().id());

        CommandePayload commande = event.commande();
        NotificationEmailDto dto = new NotificationEmailDto(
                commande.emailClient(),
                "Commande n° " + commande.id() + " confirmée",
                "Bonjour,\n\nvotre commande n° " + commande.id()
                        + " est confirmée. Montant : "
                        + montant(commande.prixTotal()) + ".\n\nMerci de votre confiance."
        );

        var violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Événement invalide eventId=" + event.eventId(), violations);
        }

        notificationService.envoyerEmail(dto);
        log.info("[Kafka] E-mail envoyé : eventId={} destinataire={}", event.eventId(), dto.destinataire());
    }

    private static String montant(BigDecimal total) {
        return total == null ? "-" : total.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}


