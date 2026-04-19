package io.github.cursodsousa.libraryapi.repository;

import io.github.cursodsousa.libraryapi.model.Autor;
import io.github.cursodsousa.libraryapi.model.GeneroLivro;
import io.github.cursodsousa.libraryapi.model.Livro;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@SpringBootTest
public class AutorRepositoryTest {

    @Autowired
    AutorRepository autorRepository;

    @Autowired
    LivroRepository livroRepository;

    @Test
    public void salvarTest() {
        Autor autor = new Autor();
        autor.setNome("Matheus");
        autor.setNacionalidade("Brasileiro");
        autor.setDataNascimento(LocalDate.of(2004,7, 6));

        var response = autorRepository.save(autor);
        System.out.println(response);
    }

    @Test
    public void atualizarTest() {
        var id = UUID.fromString("8d9b9ff8-a861-4769-b3dd-2fd211a3b53b");

        Optional<Autor> autor = autorRepository.findById(id);

        if (autor.isPresent()){
            Autor autorEncontrado = autor.get();
            autorEncontrado.setDataNascimento(LocalDate.of(2004, 1, 1));
            autorRepository.save(autorEncontrado);
        }
    }

    @Test
    public void listarTest() {
        List<Autor> lista = autorRepository.findAll();
        lista.forEach(System.out::println);
    }

    @Test
    public void countTest() {
        System.out.println(autorRepository.count());
    }

    @Test
    public void deleteTest() {
        var id = UUID.fromString("8d9b9ff8-a861-4769-b3dd-2fd211a3b53b");
        autorRepository.deleteById(id);
    }

    @Test
    public void salvarComLivrosTest(){
        Autor autor = new Autor();
        autor.setNome("Tolstoi");
        autor.setNacionalidade("Russo");
        autor.setDataNascimento(LocalDate.of(1880, 1, 1));

        Livro livro1 = new Livro();
        livro1.setIsbn("12345-12345");
        livro1.setPreco(BigDecimal.valueOf(100));
        livro1.setGenero(GeneroLivro.ROMANCE);
        livro1.setTitulo("Gerra e paz");
        livro1.setDataPublicacao(LocalDate.of(1999, 1, 1));
        livro1.setAutor(autor);

        Livro livro2 = new Livro();
        livro2.setIsbn("12345-12345");
        livro2.setPreco(BigDecimal.valueOf(100));
        livro2.setGenero(GeneroLivro.ROMANCE);
        livro2.setTitulo("A morte de Ivan Ilitch");
        livro2.setDataPublicacao(LocalDate.of(1999, 1, 1));
        livro2.setAutor(autor);

        autor.setLivros(new ArrayList<>());
        autor.getLivros().add(livro1);
        autor.getLivros().add(livro2);

        autorRepository.save(autor);
        livroRepository.saveAll(autor.getLivros());
    }

    @Test
    public void listarLivros(){
        var id = UUID.fromString("de496513-2cf5-4adc-b2eb-8fb9dff7da9e");
        var autor = autorRepository.findById(id).get();

        List<Livro> livros = livroRepository.findByAutor(autor);
        autor.setLivros(livros);

        autor.getLivros().forEach(System.out::println);
    }
}
