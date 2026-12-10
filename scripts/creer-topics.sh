#!/usr/bin/env bash
# ===========================================================================
#  Creation des 7 topics de la saga  (Git Bash / Linux / macOS)
#  Idempotent : relancable sans erreur (--if-not-exists).
#
#    ./scripts/creer-topics.sh
#
#  Variables facultatives :
#    KAFKA_CONTAINER=autre-conteneur  PARTITIONS=3  REPLICATION=1
# ===========================================================================
set -euo pipefail

KAFKA_CONTAINER="${KAFKA_CONTAINER:-kafka}"
KAFKA_BROKER="${KAFKA_BROKER:-kafka:29092}"
PARTITIONS="${PARTITIONS:-3}"
REPLICATION="${REPLICATION:-1}"

TOPICS=(
  commande.cree
  commande.client.validee
  commande.client.refusee
  commande.produit.reservee
  commande.produit.refusee
  commande.confirmee
  commande.annulee
)

command -v docker >/dev/null 2>&1 || { echo "[ERREUR] docker introuvable dans le PATH."; exit 1; }

if [ "$(docker inspect -f '{{.State.Running}}' "$KAFKA_CONTAINER" 2>/dev/null)" != "true" ]; then
  echo "[ERREUR] Le conteneur \"$KAFKA_CONTAINER\" n'est pas demarre."
  echo "         Lancez d'abord :  docker compose up -d"
  exit 1
fi

echo "Broker : $KAFKA_BROKER ($PARTITIONS partitions, replication $REPLICATION)"
echo

for TOPIC in "${TOPICS[@]}"; do
  if docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-topics.sh \
      --bootstrap-server "$KAFKA_BROKER" \
      --create --if-not-exists \
      --topic "$TOPIC" \
      --partitions "$PARTITIONS" \
      --replication-factor "$REPLICATION" >/dev/null 2>&1; then
    echo "  [OK]    $TOPIC"
  else
    echo "  [ECHEC] $TOPIC"
    exit 1
  fi
done

echo
echo "Topics presents :"
docker exec "$KAFKA_CONTAINER" /opt/kafka/bin/kafka-topics.sh --bootstrap-server "$KAFKA_BROKER" --list
