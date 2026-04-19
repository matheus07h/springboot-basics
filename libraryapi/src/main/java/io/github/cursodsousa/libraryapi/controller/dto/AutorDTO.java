package io.github.cursodsousa.libraryapi.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record AutorDTO(
        UUID id,
        @NotBlank(message = "Campo obrigatorio")
        @Size(max = 100, min = 2, message = "Campo fora do tamanho")
        String nome,
        @NotNull(message = "Campo obrigatorio")
        @Past(message = "Nao pode ser uma data futura")
        LocalDate dataNascimento,
        @NotBlank(message = "Campo obrigatorio")
        @Size(max = 50, min = 2, message = "Campo fora do tamanho")
        String nacionalidade
) {
}
