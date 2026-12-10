# MS-Ecom
## Jalon V8.0 : Gérer des transactions POST en EDA avec le pattern Saga chorégraphiée
Projet pédagogique réalisé dans le cadre de l’apprentissage par projet de la formation **J2EE avancé et Spring Boot**, destinée aux étudiants de **5e année d’ingénierie en développement à l’EMSI**, enseignée par **M. KHALIL Salim**.

Application e-commerce minimale. Le processus de commande est piloté par une
**saga chorégraphiée** : la commande est enregistrée immédiatement
(`POST` → `202`), puis chaque service réagit aux **faits** publiés sur Kafka et
publie le sien, sans appel direct entre services.

## Services

| Service | Rôle | Port |
|---|---|---|
| `commandes-service` | enregistre la commande, pilote ses états, publie les faits | 8083 |
| `clients-service` | valide le client (accepté / refusé) | 8081 |
| `catalogue-service` | détient le stock, réserve et libère | 8082 |
| `notification-service` | envoie l’e-mail de confirmation | 8084 |
| `gateway` | point d’entrée unique | 8080 |
| `service-registry` | découverte de services (Eureka) | 8761 |
| `config-server` | configuration centralisée (dépôt Git) | 8888 |

Les quatre services métier partagent le module **`contrat-event`**, un contrat
d’événements commun : une enveloppe (`eventId`, `eventVersion`, `occurredAt`,
`correlationId`, `causationId`) et une charge utile `CommandePayload`.

## Flux événementiel

```
commande.cree
  ├─ commande.client.validee ──▶ commande.produit.reservee ──▶ commande.confirmee (e-mail)
  ├─ commande.client.refusee ──▶ commande.annulee
  └─ commande.produit.refusee ─▶ commande.annulee
```
![Flux-evenement](eda-implementation-saga.png)
Les noms de topics se lisent `commande.<ce qui est traité>.<fait au passé>` : un
événement décrit ce qui s’est passé, jamais ce qu’il faut faire.

## Environnement

- Java 17, Spring Boot, Maven.
- Kafka (broker unique KRaft) + Kafka UI (`http://localhost:8090`) et Mailpit
  (`http://localhost:8025`), via `docker-compose.yml`.
- Bases H2 : `commandes` et `catalogue` sur fichier (`data/`), `clients` en mémoire.

## Diagramme de classes
![diagramme-class.png](diagramme-class.png)

## Architecture de projet
![architecture-app](architecture-app.png)