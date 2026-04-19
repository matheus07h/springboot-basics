package io.github.cursodsousa.libraryapi.repository.specs;

import io.github.cursodsousa.libraryapi.model.Autor;
import io.github.cursodsousa.libraryapi.model.GeneroLivro;
import io.github.cursodsousa.libraryapi.model.Livro;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

public class LivroSpecs {

    public static Specification<Livro> isbnEqual(String isbn) {
        return (root, query, cb) ->
                isbn == null || isbn.isBlank()
                        ? cb.conjunction()
                        : cb.equal(root.get("isbn"), isbn);
    }

    public static Specification<Livro> tituloLike(String titulo) {
        return (root, query, cb) ->
                titulo == null || titulo.isBlank()
                        ? cb.conjunction()
                        : cb.like(cb.lower(root.get("titulo")), "%" + titulo.toLowerCase() + "%");
    }

    public static Specification<Livro> generoEqual(GeneroLivro genero) {
        return (root, query, cb) ->
                genero == null ? cb.conjunction() : cb.equal(root.get("genero"), genero);
    }

    public static Specification<Livro> anoPublicacaoEqual(Integer ano) {
        return (root, query, cb) ->
                ano == null ? cb.conjunction() : cb.equal(
                        cb.function("to_char", String.class, root.get("dataPublicacao"), cb.literal("YYYY")),
                        ano.toString()
                );
    }

    public static Specification<Livro> nomeAutorLike(String nome) {
        return (root, query, cb) -> {
            if (nome == null || nome.isBlank()) return cb.conjunction();
            Join<Livro, Autor> autor = root.join("autor", JoinType.INNER);
            return cb.like(cb.lower(autor.get("nome")), "%" + nome.toLowerCase() + "%");
        };
    }
}