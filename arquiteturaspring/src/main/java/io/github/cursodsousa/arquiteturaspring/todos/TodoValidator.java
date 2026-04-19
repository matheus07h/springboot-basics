package io.github.cursodsousa.arquiteturaspring.todos;

import org.springframework.stereotype.Component;

@Component
public class TodoValidator {

    private TodoRepository repository;

    public TodoValidator(TodoRepository repository) {
        this.repository = repository;
    }

    public void validar(TodoEntity todo) {
        if (exists(todo.getDescricao())) {
            throw new IllegalArgumentException("Já existe um Todo com essa descrição!");
        }
    }

    private boolean exists(String descricao ) {
        return repository.existsByDescricao(descricao);
    }
}
