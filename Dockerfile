# -----------------------------------------------------------------------------
# Image de production : binaire natif GraalVM + AWS Lambda Web Adapter.
#
# Le binaire est compilé AVANT, par le pipeline (mvn -Pnative native:compile,
# sur ubuntu-24.04). On utilise donc une base Ubuntu 24.04 : même glibc que la
# machine de build.
#
# La même image tourne sans modification :
#   - sur AWS Lambda (Lambda Web Adapter traduit les événements en HTTP)
#   - sur ECS Fargate ou Kubernetes (l'adaptateur est inactif hors Lambda)
# -----------------------------------------------------------------------------
FROM public.ecr.aws/ubuntu/ubuntu:24.04

# Lambda Web Adapter : extension Lambda (vérifier la dernière version sur
# https://github.com/awslabs/aws-lambda-web-adapter)
COPY --from=public.ecr.aws/awsguru/aws-lambda-adapter:0.9.1 /lambda-adapter /opt/extensions/lambda-adapter

RUN useradd --system --uid 10001 app
WORKDIR /app
COPY target/portfolio-api /app/portfolio-api
USER app

ENV AWS_LWA_PORT=8080 \
    AWS_LWA_READINESS_CHECK_PATH=/health

EXPOSE 8080
ENTRYPOINT ["/app/portfolio-api"]
