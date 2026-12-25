package com.itsblyo.andespay.mensajeria;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

/** Envoltura común: el id permite descartar repetidos y el tipo, saber cómo leer los datos. */
public record Sobre(UUID id, String tipo, Instant ocurrido, JsonNode datos) {
}
