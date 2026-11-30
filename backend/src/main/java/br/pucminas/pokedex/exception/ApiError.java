package br.pucminas.pokedex.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Corpo JSON padrão das respostas de erro da API.
 * {@code fields} traz os erros de validação por campo (ex.: { "hp": "HP deve ser entre 1 e 255" }).
 */
public record ApiError(Instant timestamp, int status, String error, String message, Map<String, String> fields) {
}
