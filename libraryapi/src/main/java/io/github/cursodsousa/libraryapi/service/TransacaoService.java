package io.github.cursodsousa.libraryapi.service;

import io.github.cursodsousa.libraryapi.model.Autor;
import io.github.cursodsousa.libraryapi.model.GeneroLivro;
import io.github.cursodsousa.libraryapi.model.Livro;
import io.github.cursodsousa.libraryapi.repository.AutorRepository;
import io.github.cursodsousa.libraryapi.repository.LivroRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class TransacaoService {

    @Autowired
    AutorRepository autorRepository;
    @Autowired
    LivroRepository livroRepository;

    @Transactional
    public void executar(){
        Autor autor = new Autor();
        autor.setNome("Jorge");
        autor.setNacionalidade("Brasileiro");
        autor.setDataNascimento(LocalDate.of(2000,1, 1));

        autorRepository.save(autor);

        Livro livro = new Livro();
        livro.setIsbn("12345-12345");
        livro.setPreco(BigDecimal.valueOf(100));
        livro.setGenero(GeneroLivro.FICCAO);
        livro.setTitulo("Transaction test");
        livro.setDataPublicacao(LocalDate.of(1980, 1, 1));
        livro.setAutor(autor);

        livroRepository.save(livro);

        if(autor.getNome().equals("Jorge")){
            throw new RuntimeException("Rollback");
        }
    }

    @Transactional
    public void managedState(){
        var livro = livroRepository.findById(UUID.fromString("29b4ad82-98e4-49b5-95fc-69b11339fcd7")).orElse(null);
        livro.setDataPublicacao(LocalDate.of(2020, 1, 1));

        //livroRepository.save(livro); (the transaction will save the changes)
    }
}
