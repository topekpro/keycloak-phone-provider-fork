#!/bin/sh

if [ "$1" = "test" ] || [[ @project.version@ = *"snapshot" ]] || [[ @project.version@ = *"SNAPSHOT" ]]
then
  docker build -t topekpro/keycloak:@version.keycloak@_phone-@project.version@ .
else
  docker buildx build . --platform linux/amd64,linux/arm64 --progress=plain --push -t topekpro/keycloak:@version.keycloak@_phone-@project.version@
fi
