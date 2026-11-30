#!/bin/bash
# Se ejecuta en el nodo manager (vía AWS Systems Manager) para desplegar una versión del stack.
# Uso: desplegar-stack.sh <registro-base> <tag> <region> [nodos-esperados] [proyecto]
#   registro-base  ej. 123456789012.dkr.ecr.us-east-1.amazonaws.com/encomiendas
#   tag            SHA del commit (versión de las imágenes)
set -euo pipefail
export HOME=/root   # SSM no define HOME y docker login lo necesita

REGISTRO_BASE=$1
TAG=$2
REGION=$3
NODOS_ESPERADOS=${4:-3}
PROYECTO=${5:-encomiendas}
DIRECTORIO=$(cd "$(dirname "$0")/../.." && pwd)

echo "== 1. Esperando a que Docker y el Swarm estén activos"
for intento in $(seq 1 60); do
    if docker info --format '{{.Swarm.ControlAvailable}}' 2>/dev/null | grep -q true; then break; fi
    if [ "$intento" -eq 60 ]; then echo "El Swarm no está activo en este nodo" >&2; exit 1; fi
    sleep 5
done

echo "== 2. Esperando a que se unan los $NODOS_ESPERADOS nodos"
for intento in $(seq 1 60); do
    LISTOS=$(docker node ls --format '{{.Status}}' | grep -c Ready || true)
    if [ "$LISTOS" -ge "$NODOS_ESPERADOS" ]; then break; fi
    echo "   nodos listos: $LISTOS"
    sleep 10
done
docker node ls

echo "== 3. Iniciando sesión en ECR"
aws ecr get-login-password --region "$REGION" \
    | docker login --username AWS --password-stdin "${REGISTRO_BASE%%/*}"

echo "== 4. Secret de SQL Server"
if docker secret inspect mssql_sa_password > /dev/null 2>&1; then
    echo "   el secret ya existe"
else
    aws ssm get-parameter --region "$REGION" --name "/$PROYECTO/mssql-sa-password" --with-decryption \
        --query Parameter.Value --output text | tr -d '\n' | docker secret create mssql_sa_password -
    echo "   secret creado desde SSM Parameter Store"
fi

echo "== 5. Desplegando el stack (versión $TAG)"
export REGISTRY=$REGISTRO_BASE
export TAG
GATEWAY_SECRET=$(aws ssm get-parameter --region "$REGION" --name "/$PROYECTO/gateway-secret" --with-decryption \
    --query Parameter.Value --output text 2> /dev/null || true)
export GATEWAY_SECRET
SQS_URL=$(aws ssm get-parameter --region "$REGION" --name "/$PROYECTO/sqs-url" \
    --query Parameter.Value --output text 2> /dev/null || true)
export SQS_URL
export AWS_REGION=$REGION
echo "   cola de eventos: ${SQS_URL:-<sin cola>}"
docker stack deploy --with-registry-auth --prune -c "$DIRECTORIO/swarm/docker-stack.yml" "$PROYECTO"

echo "== 6. Estado inicial de los servicios"
sleep 15
docker stack services "$PROYECTO"
