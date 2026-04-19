package io.github.cursodsousa.libraryapi.repository;

import io.github.cursodsousa.libraryapi.model.Autor;
import io.github.cursodsousa.libraryapi.model.GeneroLivro;
import io.github.cursodsousa.libraryapi.model.Livro;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@SpringBootTest
class LivroRepositoryTest {

    @Autowired
    LivroRepository livroRepository;

    @Autowired
    AutorRepository autorRepository;

    @Test
    void salvarTest(){
        Livro livro = new Livro();
        livro.setIsbn("12345-12345");
        livro.setPreco(BigDecimal.valueOf(100));
        livro.setGenero(GeneroLivro.FICCAO);
        livro.setTitulo("Test");
        livro.setDataPublicacao(LocalDate.of(1980, 1, 1));

        Autor autor = autorRepository.findById(UUID.fromString("0ec6d0e6-af0b-4546-9899-0c335e52dabc")).orElse(null);
        livro.setAutor(autor);

        livroRepository.save(livro);
    }

    @Test
    void salvarCascadeTest(){
        Livro livro = new Livro();
        livro.setIsbn("12345-12345");
        livro.setPreco(BigDecimal.valueOf(100));
        livro.setGenero(GeneroLivro.FICCAO);
        livro.setTitulo("Test");
        livro.setDataPublicacao(LocalDate.of(1980, 1, 1));

        Autor autor = new Autor();
        autor.setNome("João");
        autor.setNacionalidade("Brasileiro");
        autor.setDataNascimento(LocalDate.of(2004,7, 6));

        livro.setAutor(autor);

        livroRepository.save(livro);
    }

    @Test
    void atualizarAutor(){
        UUID id = UUID.fromString("93ba0c69-6a9e-4cff-9e64-4e5d56869471");
        var livro = livroRepository.findById(id).orElse(null);

        UUID idAutor = UUID.fromString("0ae93f5e-b998-4af9-bbe7-b6ff8e715908");
        Autor autor = autorRepository.findById(idAutor).orElse(null);

        livro.setAutor(autor);
        livroRepository.save(livro);
    }

    @Test
    void deletar(){
        UUID id = UUID.fromString("93ba0c69-6a9e-4cff-9e64-4e5d56869471");
        livroRepository.deleteById(id);
    }

    @Test
    public void buscarLivroTest(){
        UUID id = UUID.fromString("bb6d362b-b2dd-4e60-94c6-4b4a28f9b613");
        Livro livro = livroRepository.findById(id).orElse(null);
        System.out.println(livro.getTitulo());
    }

    @Test
    public void buscaPorTituloTest(){
        List<Livro> lista = livroRepository.findByTitulo("Gerra e paz");
        lista.forEach(System.out::println);
    }

    @Test
    public void buscaPorTituloEPrecoTest(){
        List<Livro> lista = livroRepository.findByTituloAndPreco("Gerra e paz", BigDecimal.valueOf(100));
        lista.forEach(System.out::println);
    }

    @Test
    public void ordenarPorTituloTest(){
        List<Livro> lista = livroRepository.listarLivrosPorTitulo();
        lista.forEach(System.out::println);
    }

    @Test
    public void listarPorGeneroTest(){
        var result = livroRepository.findByGenero(GeneroLivro.ROMANCE);
        result.forEach(System.out::println);
    }

    @Test
    public void listarPorGeneroPositionalTest(){
        var result = livroRepository.findByGeneroPositional(GeneroLivro.ROMANCE, "preco");
        result.forEach(System.out::println);
    }

    @Test
    public void deletePorGeneroTest(){
        livroRepository.deleteByGenero(GeneroLivro.CIENCIA);
    }
}