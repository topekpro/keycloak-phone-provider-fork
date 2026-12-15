#!/bin/sh

docker run \
    -p 8080:8080 \
    -p 9000:9000 \
    -e KEYCLOAK_ADMIN=admin \
    -e KEYCLOAK_ADMIN_PASSWORD=admin \
    topekpro/keycloak:25.0.6_phone-2.4.1-snapshot start-dev --spi-phone-default-service=dummy