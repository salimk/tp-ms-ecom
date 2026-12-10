@echo off
REM ===========================================================================
REM  Creation des 7 topics de la saga choregraphiee  (Windows / cmd.exe)
REM  Idempotent : relancable sans erreur (--if-not-exists).
REM
REM    scripts\creer-topics.bat
REM
REM  Variantes (facultatif) :
REM    set KAFKA_CONTAINER=autre-conteneur
REM    set PARTITIONS=3
REM ===========================================================================
setlocal enabledelayedexpansion

if "%KAFKA_CONTAINER%"=="" set KAFKA_CONTAINER=kafka
if "%KAFKA_BROKER%"==""    set KAFKA_BROKER=kafka:29092
if "%PARTITIONS%"==""      set PARTITIONS=3
if "%REPLICATION%"==""     set REPLICATION=1

set TOPICS=commande.cree commande.client.validee commande.client.refusee commande.produit.reservee commande.produit.refusee commande.confirmee commande.annulee

REM --- Docker est-il la ? -----------------------------------------------------
where docker >nul 2>&1
if errorlevel 1 (
    echo [ERREUR] docker introuvable dans le PATH.
    exit /b 1
)

REM --- Le conteneur Kafka tourne-t-il ? --------------------------------------
for /f "delims=" %%R in ('docker inspect -f "{{.State.Running}}" %KAFKA_CONTAINER% 2^>nul') do set RUNNING=%%R
if not "%RUNNING%"=="true" (
    echo [ERREUR] Le conteneur "%KAFKA_CONTAINER%" n'est pas demarre.
    echo          Lancez d'abord :  docker compose up -d
    exit /b 1
)

echo Broker : %KAFKA_BROKER%  ^(%PARTITIONS% partitions, replication %REPLICATION%^)
echo.

for %%T in (%TOPICS%) do (
    docker exec %KAFKA_CONTAINER% /opt/kafka/bin/kafka-topics.bat --bootstrap-server %KAFKA_BROKER% --create --if-not-exists --topic %%T --partitions %PARTITIONS% --replication-factor %REPLICATION% >nul 2>&1
    if errorlevel 1 (
        docker exec %KAFKA_CONTAINER% /opt/kafka/bin/kafka-topics.sh --bootstrap-server %KAFKA_BROKER% --create --if-not-exists --topic %%T --partitions %PARTITIONS% --replication-factor %REPLICATION% >nul 2>&1
    )
    if errorlevel 1 (
        echo   [ECHEC] %%T
        exit /b 1
    ) else (
        echo   [OK]    %%T
    )
)

echo.
echo Topics presents :
docker exec %KAFKA_CONTAINER% /opt/kafka/bin/kafka-topics.sh --bootstrap-server %KAFKA_BROKER% --list

endlocal
