#!/usr/bin/env bash
# -----------------------------------------------------------------------------
# Déploie une image sur la Lambda, avec retour arrière automatique.
#
#   1. met à jour le code de la fonction avec la nouvelle image
#   2. publie une nouvelle version (immuable)
#   3. fait pointer l'alias "live" (appelé par API Gateway) vers cette version
#   4. teste /health ; en cas d'échec, l'alias revient sur l'ancienne version
#
# Usage : deploy-lambda.sh <nom-fonction> <uri-image> <url-api>
# -----------------------------------------------------------------------------
set -euo pipefail

FUNCTION="$1"
IMAGE="$2"
API_URL="$3"
ALIAS="live"

if [[ -z "$FUNCTION" ]]; then
  echo "::notice::Variable LAMBDA_NAME vide (infra pas encore créée) : image poussée, déploiement ignoré."
  exit 0
fi

if ! ERROR=$(aws lambda get-function --function-name "$FUNCTION" 2>&1 > /dev/null); then
  # Seule l'absence de la fonction est un cas normal ; un refus d'accès ou une
  # mauvaise région doivent faire échouer le pipeline.
  if [[ "$ERROR" == *ResourceNotFoundException* ]]; then
    echo "::notice::La fonction $FUNCTION n'existe pas encore (premier déploiement) : image poussée, déploiement ignoré."
    echo "::notice::Reporte le tag dans initial_image_tag de portfolio-infra, puis applique l'infra."
    exit 0
  fi
  echo "::error::$ERROR"
  exit 1
fi

PREVIOUS=$(aws lambda get-alias --function-name "$FUNCTION" --name "$ALIAS" --query FunctionVersion --output text)
echo "Version actuelle de l'alias $ALIAS : $PREVIOUS"

aws lambda update-function-code --function-name "$FUNCTION" --image-uri "$IMAGE" > /dev/null
aws lambda wait function-updated-v2 --function-name "$FUNCTION"

VERSION=$(aws lambda publish-version --function-name "$FUNCTION" \
  --description "commit ${GITHUB_SHA:-local}" --query Version --output text)
aws lambda wait function-active-v2 --function-name "$FUNCTION" --qualifier "$VERSION"
echo "Nouvelle version publiée : $VERSION"

aws lambda update-alias --function-name "$FUNCTION" --name "$ALIAS" --function-version "$VERSION" > /dev/null
echo "Alias $ALIAS -> $VERSION"

# Test de fumée (le premier appel inclut le démarrage à froid)
for attempt in 1 2 3 4 5; do
  if curl --silent --fail --max-time 15 "$API_URL/health" > /dev/null; then
    echo "Test de fumée OK (essai $attempt)"
    exit 0
  fi
  echo "Test de fumée en échec (essai $attempt), nouvel essai dans 5 s…"
  sleep 5
done

echo "::error::La nouvelle version ne répond pas : retour arrière sur la version $PREVIOUS"
aws lambda update-alias --function-name "$FUNCTION" --name "$ALIAS" --function-version "$PREVIOUS" > /dev/null
exit 1
