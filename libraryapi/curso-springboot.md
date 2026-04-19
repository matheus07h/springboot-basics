# Curso Completo de Spring Boot — Library API

> Curso prático e detalhado de Spring Boot 3.x baseado no projeto **libraryapi**. Cobre desde a configuração do projeto até persistência com JPA/Hibernate, validação, tratamento global de exceções, mapeamento DTO ↔ Entity com MapStruct, transações e testes de repositório.

---

## Sumário

1. [Visão geral do projeto](#1-visão-geral-do-projeto)
2. [Configuração do projeto (Maven, dependências, Java 21)](#2-configuração-do-projeto)
3. [Estrutura em camadas](#3-estrutura-em-camadas)
4. [Bootstrap da aplicação Spring Boot](#4-bootstrap-da-aplicação)
5. [Configuração de banco de dados (HikariCP + PostgreSQL)](#5-configuração-de-banco-de-dados)
6. [Modelagem com JPA — Entidades e relacionamentos](#6-modelagem-com-jpa)
7. [Auditoria de entidades (`@CreatedDate` / `@LastModifiedDate`)](#7-auditoria-de-entidades)
8. [Repositórios Spring Data JPA](#8-repositórios-spring-data-jpa)
9. [Camada de Serviço (regras de negócio)](#9-camada-de-serviço)
10. [Validadores customizados](#10-validadores-customizados)
11. [DTOs com `record` e Bean Validation](#11-dtos-com-record-e-bean-validation)
12. [Mapeamento com MapStruct](#12-mapeamento-com-mapstruct)
13. [Controllers REST](#13-controllers-rest)
14. [Tratamento global de exceções](#14-tratamento-global-de-exceções)
15. [Transações com `@Transactional`](#15-transações)
16. [Consultas com `@Query`, JPQL e Query by Example](#16-consultas-avançadas)
17. [Testes com Spring Boot Test](#17-testes)
18. [Exercícios práticos](#18-exercícios-práticos)

---

## 1. Visão geral do projeto

A **Library API** é uma aplicação REST que gerencia **autores** e **livros**. Ela demonstra os pilares do Spring Boot moderno:

- API REST com Spring Web
- Persistência com Spring Data JPA + Hibernate
- Banco PostgreSQL com pool HikariCP
- Validação com Jakarta Bean Validation
- Mapeamento DTO ↔ Entidade com MapStruct
- Tratamento global de erros
- Auditoria automática de timestamps
- Lombok para reduzir boilerplate

**Domínio**: um `Autor` possui vários `Livros` (relacionamento `1:N`). Cada `Livro` tem um único `Autor`. O sistema impede o cadastro duplicado de autores e impede a remoção de autores que ainda possuem livros.

---

## 2. Configuração do projeto

### 2.1 `pom.xml` — pontos importantes

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.3.2</version>
</parent>

<properties>
    <java.version>21</java.version>
    <org.mapstruct.version>1.6.0</org.mapstruct.version>
    <lombok-mapstruct-binding.version>0.2.0</lombok-mapstruct-binding.version>
</properties>
```

**Starters utilizados:**

| Starter | Para quê |
|---------|----------|
| `spring-boot-starter-web` | Servidor embutido (Tomcat) + Spring MVC para REST |
| `spring-boot-starter-data-jpa` | Hibernate + Spring Data JPA |
| `spring-boot-starter-validation` | Jakarta Bean Validation (Hibernate Validator) |
| `mapstruct` | Geração de mappers DTO ↔ Entity em tempo de compilação |
| `postgresql` | Driver JDBC do Postgres (escopo `runtime`) |
| `lombok` | Geração de getters/setters/construtores |
| `spring-boot-starter-test` | JUnit 5, AssertJ, Mockito |

### 2.2 Annotation processors

A integração **Lombok + MapStruct** exige processadores de anotação configurados no `maven-compiler-plugin`. A ordem importa: `lombok` → `lombok-mapstruct-binding` → `mapstruct-processor`.

```xml
<annotationProcessorPaths>
    <path><groupId>org.projectlombok</groupId><artifactId>lombok</artifactId>...</path>
    <path><groupId>org.projectlombok</groupId><artifactId>lombok-mapstruct-binding</artifactId>...</path>
    <path><groupId>org.mapstruct</groupId><artifactId>mapstruct-processor</artifactId>...</path>
</annotationProcessorPaths>
```

---

## 3. Estrutura em camadas

```
io.github.cursodsousa.libraryapi
├── Application.java                  ← bootstrap
├── config/
│   └── DatabaseConfiguration.java    ← bean DataSource (Hikari)
├── controller/
│   ├── AutorController.java          ← endpoints /autores
│   ├── LivroController.java          ← endpoints /livros
│   ├── GenericController.java        ← interface utilitária (header Location)
│   ├── common/
│   │   └── GlobalExceptionHandler.java
│   ├── dto/                          ← records de entrada/saída
│   └── mappers/                      ← MapStruct
├── exceptions/                       ← exceções de domínio
├── model/                            ← entidades JPA + enum
├── repository/                       ← interfaces Spring Data
├── service/                          ← regras de negócio
└── validator/                        ← validações customizadas
```

Esta organização segue o padrão **MVC em camadas**: Controller → Service → Repository → Model.

---

## 4. Bootstrap da aplicação

```java
@SpringBootApplication
@EnableJpaAuditing
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
```

- `@SpringBootApplication`: composição de `@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan`. Faz o scan a partir do pacote raiz.
- `@EnableJpaAuditing`: habilita o preenchimento automático dos campos anotados com `@CreatedDate` e `@LastModifiedDate`.

---

## 5. Configuração de banco de dados

### 5.1 `application.yml`

```yaml
spring:
  application:
    name: libraryapi
  datasource:
    url: jdbc:postgresql://localhost:5432/library
    username: postgres
    password: postgres
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: none
```

> `ddl-auto: none` significa que **o Hibernate não altera o schema** — você é responsável por criar as tabelas via migrations ou SQL manual. Para desenvolvimento rápido, `update` ou `create-drop` podem ser usados.

### 5.2 DataSource customizado com HikariCP

```java
@Configuration
public class DatabaseConfiguration {

    @Value("${spring.datasource.url}") String url;
    @Value("${spring.datasource.username}") String username;
    @Value("${spring.datasource.password}") String password;
    @Value("${spring.datasource.driver-class-name}") String driver;

    @Bean
    public DataSource hikariDataSource(){
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName(driver);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(1);
        config.setPoolName("library-db-poll");
        config.setMaxLifetime(600000);
        config.setConnectionTimeout(100000);
        config.setConnectionTestQuery("select 1");
        return new HikariDataSource(config);
    }
}
```

**Conceitos:**
- `@Configuration` marca a classe como fonte de beans.
- `@Bean` registra o `DataSource` no contexto Spring (substitui o auto-configurado).
- `@Value("${...}")` injeta valores do `application.yml`.
- `HikariCP` é o pool de conexões padrão e mais performático do Spring Boot.

**Parâmetros do pool:**
- `maximumPoolSize` — máx. de conexões abertas
- `minimumIdle` — mínimo mantido aberto
- `maxLifetime` — TTL de uma conexão
- `connectionTimeout` — espera máxima por conexão livre
- `connectionTestQuery` — query de health check

---

## 6. Modelagem com JPA

### 6.1 Entidade `Autor`

```java
@Entity
@Table(name = "autor", schema = "public")
@Data
@ToString(exclude = "livros")
@EntityListeners(AuditingEntityListener.class)
public class Autor {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "nome", length = 100, nullable = false)
    private String nome;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Column(name = "nacionalidade", length = 50, nullable = false)
    private String nacionalidade;

    @OneToMany(mappedBy = "autor", fetch = FetchType.LAZY)
    private List<Livro> livros;

    @CreatedDate @Column(name = "data_cadastro")
    private LocalDateTime dataCadastro;

    @LastModifiedDate @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;

    @Column(name = "id_usuario")
    private UUID idUsuario;
}
```

**Anotações JPA explicadas:**

| Anotação | Função |
|----------|--------|
| `@Entity` | Marca como entidade gerenciada pelo JPA |
| `@Table` | Define nome da tabela e schema |
| `@Id` | Chave primária |
| `@GeneratedValue(strategy = GenerationType.UUID)` | Hibernate gera UUIDs automaticamente |
| `@Column` | Mapeia coluna; permite `length`, `nullable`, `precision`, `scale` |
| `@OneToMany(mappedBy = "autor")` | Lado **inverso** do relacionamento. `mappedBy` aponta para o atributo da outra entidade que é o "dono" |
| `@EntityListeners(AuditingEntityListener.class)` | Habilita auditoria nesta entidade |

**Lombok:**
- `@Data` gera getters/setters/`equals`/`hashCode`/`toString`.
- `@ToString(exclude = "livros")` evita stack overflow recursivo em relacionamentos bidirecionais.

### 6.2 Entidade `Livro`

```java
@Entity
@Table(name = "livro")
@Data
@ToString(exclude = "autor")
@EntityListeners(AuditingEntityListener.class)
public class Livro {

    @Id @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "isbn", length = 50, nullable = false)
    private String isbn;

    @Column(name = "titulo", length = 150, nullable = false)
    private String titulo;

    @Column(name = "data_publicacao")
    private LocalDate dataPublicacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "genero", length = 30, nullable = false)
    private GeneroLivro genero;

    @Column(name = "preco", precision = 18, scale = 2)
    private BigDecimal preco;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_autor")
    private Autor autor;

    @CreatedDate @Column(name = "data_cadastro")
    private LocalDateTime dataCadastro;

    @LastModifiedDate @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;

    @Column(name = "id_usuario")
    private UUID idUsuario;
}
```

**Pontos-chave:**
- `@Enumerated(EnumType.STRING)` — armazena o nome do enum (`"FICCAO"`) em vez do ordinal (mais seguro contra refactor).
- `@ManyToOne` — lado **dono** do relacionamento. `@JoinColumn(name = "id_autor")` especifica a chave estrangeira.
- `FetchType.LAZY` — não carrega o autor automaticamente. Reduz I/O, mas exige sessão ativa para acesso.
- `BigDecimal` com `precision = 18, scale = 2` — padrão para valores monetários.

### 6.3 Enum `GeneroLivro`

```java
public enum GeneroLivro {
    FICCAO, FANTASIA, MISTERIO, ROMANCE, BIOGRAFIA, CIENCIA
}
```

---

## 7. Auditoria de entidades

Combinação de três peças:

1. `@EnableJpaAuditing` na classe `Application`.
2. `@EntityListeners(AuditingEntityListener.class)` na entidade.
3. Campos com `@CreatedDate` (preenchido no insert) e `@LastModifiedDate` (atualizado no update).

Resultado: as colunas `data_cadastro` e `data_atualizacao` são preenchidas automaticamente pelo Spring Data JPA, sem código manual.

---

## 8. Repositórios Spring Data JPA

### 8.1 `AutorRepository`

```java
public interface AutorRepository extends JpaRepository<Autor, UUID> {
    List<Autor> findByNome(String nome);
    List<Autor> findByNacionalidade(String nacionalidade);
    List<Autor> findByNomeAndNacionalidade(String nome, String nacionalidade);

    Optional<Autor> findByNomeAndDataNascimentoAndNacionalidade(
            String nome, LocalDate dataNascimento, String nacionalidade
    );
}
```

Apenas **declarando métodos**, o Spring Data implementa em runtime. As palavras-chave `findBy`, `And`, `Or`, `Between`, `Like`, `OrderBy` são interpretadas.

### 8.2 `LivroRepository` — `@Query`, `@Param`, `@Modifying`

```java
public interface LivroRepository extends JpaRepository<Livro, UUID> {

    List<Livro> findByAutor(Autor autor);
    List<Livro> findByTitulo(String titulo);
    List<Livro> findByTituloAndPreco(String titulo, BigDecimal preco);

    @Query(" select l from Livro as l order by l.titulo ")
    List<Livro> listarLivrosPorTitulo();

    @Query(" select l from Livro l where l.genero = :genero ")
    List<Livro> findByGenero(@Param("genero") GeneroLivro generoLivro);

    @Query(" select l from Livro l where l.genero = ?1 order by ?2 ")
    List<Livro> findByGeneroPositional(@Param("genero") GeneroLivro generoLivro, String propriedade);

    @Modifying
    @Transactional
    @Query(" delete from Livro where genero = ?1 ")
    void deleteByGenero(GeneroLivro generoLivro);

    boolean existsByAutor(Autor autor);
}
```

**Conceitos:**
- **JPQL** (`select l from Livro l ...`) — opera sobre **entidades**, não tabelas.
- `@Param("genero")` — bind nomeado.
- `?1`, `?2` — bind posicional.
- `@Modifying` — necessário para `update`/`delete`.
- `@Transactional` — operações de modificação exigem transação.
- `existsByAutor` — query derivada que retorna `boolean` (otimizada — `COUNT > 0`).

---

## 9. Camada de serviço

A regra: **controllers nunca chamam repositórios diretamente**. Tudo passa pelo serviço, onde ficam regras de negócio e validações.

### 9.1 `AutorService`

```java
@Service
@RequiredArgsConstructor
public class AutorService {

    private final AutorRepository repository;
    private final AutorValidator validator;
    private final LivroRepository livroRepository;

    public Autor salvar(Autor autor){
        validator.validar(autor);
        return repository.save(autor);
    }

    public Optional<Autor> obterPorId(UUID id){
        return repository.findById(id);
    }

    public void deletar(Autor autor){
        if (possuiLivro(autor)) {
            throw new NaoPermitidoException("Autor possui livros");
        }
        repository.delete(autor);
    }

    public List<Autor> pesquisaByExample(String nome, String nacionalidade){
        var autor = new Autor();
        autor.setNome(nome);
        autor.setNacionalidade(nacionalidade);

        ExampleMatcher exampleMatcher = ExampleMatcher
                .matching()
                .withIgnorePaths("id", "dataNascimento")
                .withIgnoreNullValues()
                .withIgnoreCase()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING);

        Example<Autor> autorExample = Example.of(autor, exampleMatcher);
        return repository.findAll(autorExample);
    }

    public void atualizar(Autor autor){
        if (autor.getId() == null){
            throw new IllegalArgumentException("Autor não existe");
        }
        validator.validar(autor);
        repository.save(autor);
    }

    public boolean possuiLivro(Autor autor){
        return livroRepository.existsByAutor(autor);
    }
}
```

**Padrões aplicados:**
- `@Service` — estereótipo de componente.
- `@RequiredArgsConstructor` (Lombok) — gera construtor com os campos `final` → **injeção via construtor**, abordagem recomendada.
- `repository.save(...)` — comportamento dual: insert se `id` for `null`, update caso contrário.
- **Query by Example** (`pesquisaByExample`) — busca dinâmica baseada em uma entidade-protótipo, sem precisar escrever JPQL.

### 9.2 `LivroService`

```java
@Service
@RequiredArgsConstructor
public class LivroService {
    private final LivroRepository repository;

    public Livro salvar(Livro livro) { return repository.save(livro); }
    public Optional<Livro> obterPorId(UUID id){ return repository.findById(id); }
}
```

---

## 10. Validadores customizados

Quando a validação depende do **estado do banco** (ex: unicidade), Bean Validation puro não basta. Crie um `Validator` separado:

```java
@Component
public class AutorValidator {

    private AutorRepository repository;

    public AutorValidator(AutorRepository repository) {
        this.repository = repository;
    }

    public void validar(Autor autor){
        if (existeAutor(autor)){
            throw new RegistroDuplicadoException("Autor já cadastrado");
        }
    }

    private boolean existeAutor(Autor autor){
        Optional<Autor> autorEncontrado = repository.findByNomeAndDataNascimentoAndNacionalidade(
                autor.getNome(), autor.getDataNascimento(), autor.getNacionalidade()
        );

        if (autor.getId() == null){
            return autorEncontrado.isPresent();
        }
        return !autor.getId().equals(autorEncontrado.get().getId()) && autorEncontrado.isPresent();
    }
}
```

Note a regra fina: ao **atualizar** (id != null), só conta como duplicado se for outro registro com o mesmo conjunto de campos.

---

## 11. DTOs com `record` e Bean Validation

`record` (Java 14+) é ideal para DTOs imutáveis: sem getters, setters, `equals` e `hashCode` boilerplate.

### 11.1 `AutorDTO`

```java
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
) {}
```

**Constraints utilizadas:**

| Anotação | Verificação |
|----------|-------------|
| `@NotBlank` | String não nula nem vazia (após `trim`) |
| `@NotNull` | Não nulo (qualquer tipo) |
| `@Size(min, max)` | Comprimento da String/coleção |
| `@Past` | Data anterior a hoje |
| `@ISBN` | (Hibernate Validator) ISBN válido |

### 11.2 `CadastroLivroDTO`

```java
public record CadastroLivroDTO(
        @ISBN @NotBlank(message = "Campo obrigatorio.") String isbn,
        @NotBlank(message = "Campo obrigatorio.") String titulo,
        @NotNull(message = "Campo obrigatorio.")
        @Past(message = "Não pode ser data futura") LocalDate dataPublicacao,
        GeneroLivro genero,
        BigDecimal preco,
        @NotNull(message = "Campo obrigatorio.") UUID idAutor
) {}
```

### 11.3 DTOs de erro

```java
public record ErroCampo(String campo, String erro) {}

public record ErroResposta(int status, String mensagem, List<ErroCampo> erros) {
    public static ErroResposta respostaPadrao(String mensagem){
        return new ErroResposta(HttpStatus.BAD_REQUEST.value(), mensagem, List.of());
    }
    public static ErroResposta conflito(String mensagem) {
        return new ErroResposta(HttpStatus.CONFLICT.value(), mensagem, List.of());
    }
}
```

Métodos estáticos de fábrica padronizam respostas comuns.

---

## 12. Mapeamento com MapStruct

### 12.1 `AutorMapper` (interface)

```java
@Mapper(componentModel = "spring")
public interface AutorMapper {

    @Mapping(source = "nome", target = "nome")
    Autor toEntity(AutorDTO dto);

    AutorDTO toDTO(Autor autor);
}
```

- `componentModel = "spring"` — gera o mapper como bean Spring (injetável via `@Autowired` / construtor).
- O processador de anotações cria a implementação em **tempo de compilação** (`AutorMapperImpl.java` em `target/generated-sources`).

### 12.2 `LivroMapper` (classe abstrata)

```java
@Mapper(componentModel = "spring", uses = AutorMapper.class)
public abstract class LivroMapper {

    @Autowired
    AutorRepository repository;

    @Mapping(
        target = "autor",
        expression = "java( repository.findById(dto.idAutor()).orElse(null) )"
    )
    public abstract Livro toEntity(CadastroLivroDTO dto);

    public abstract ResultadoPesquisaLivroDTO toDTO(Livro livro);
}
```

**Por que classe abstrata?** Para permitir `@Autowired` de dependências (não suportado em `interface`). O `expression` escreve código Java diretamente no método gerado, permitindo buscar o `Autor` pelo ID enviado no DTO.

`uses = AutorMapper.class` — instrui o MapStruct a delegar conversões aninhadas (`Autor` → `AutorDTO`).

---

## 13. Controllers REST

### 13.1 Interface utilitária `GenericController`

```java
public interface GenericController {
    default URI gerarHeaderLocation(UUID id){
        return ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}
```

Gera o header `Location` para respostas `201 Created` (boa prática REST).

### 13.2 `AutorController`

```java
@RestController
@RequestMapping("autores")
@RequiredArgsConstructor
public class AutorController implements GenericController {

    private final AutorService service;
    private final AutorMapper mapper;

    @PostMapping
    public ResponseEntity<Void> salvar(@RequestBody @Valid AutorDTO dto) {
        Autor autor = mapper.toEntity(dto);
        service.salvar(autor);
        URI location = gerarHeaderLocation(autor.getId());
        return ResponseEntity.created(location).build();
    }

    @GetMapping("{id}")
    public ResponseEntity<AutorDTO> obterDetalhes(@PathVariable("id") String id) {
        var idAutor = UUID.fromString(id);
        return service.obterPorId(idAutor)
                .map(autor -> ResponseEntity.ok(mapper.toDTO(autor)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("{id}")
    public ResponseEntity<Void> deletar(@PathVariable("id") String id) {
        var idAutor = UUID.fromString(id);
        Optional<Autor> autorOptional = service.obterPorId(idAutor);
        if (autorOptional.isEmpty()) return ResponseEntity.notFound().build();
        service.deletar(autorOptional.get());
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<AutorDTO>> pesquisar(
            @RequestParam(value = "nome", required = false) String nome,
            @RequestParam(value = "nacionalidade", required = false) String nacionalidade) {
        List<Autor> response = service.pesquisaByExample(nome, nacionalidade);
        List<AutorDTO> lista = response.stream().map(mapper::toDTO).collect(Collectors.toList());
        return ResponseEntity.ok(lista);
    }

    @PutMapping("{id}")
    public ResponseEntity<Void> atualizar(
            @PathVariable("id") String id, @RequestBody @Valid AutorDTO dto) {
        var idAutor = UUID.fromString(id);
        Optional<Autor> autorOptional = service.obterPorId(idAutor);
        if (autorOptional.isEmpty()) return ResponseEntity.notFound().build();

        var autor = autorOptional.get();
        autor.setNome(dto.nome());
        autor.setNacionalidade(dto.nacionalidade());
        autor.setDataNascimento(dto.dataNascimento());
        service.atualizar(autor);
        return ResponseEntity.noContent().build();
    }
}
```

**Anotações HTTP:**

| Anotação | Verbo HTTP | Status convencional |
|----------|------------|---------------------|
| `@PostMapping` | POST | 201 Created + header Location |
| `@GetMapping` | GET | 200 OK / 404 Not Found |
| `@PutMapping` | PUT | 204 No Content |
| `@DeleteMapping` | DELETE | 204 No Content |
| `@RequestBody` | corpo JSON desserializado |
| `@PathVariable` | parte da URL |
| `@RequestParam` | querystring |
| `@Valid` | aciona Bean Validation |

### 13.3 `LivroController`

```java
@RestController
@RequestMapping("livros")
@RequiredArgsConstructor
public class LivroController implements GenericController {

    private final LivroService service;
    private final LivroMapper mapper;

    @PostMapping
    public ResponseEntity<Void> salvar(@RequestBody @Valid CadastroLivroDTO dto) {
        Livro livro = mapper.toEntity(dto);
        service.salvar(livro);
        var url = gerarHeaderLocation(livro.getId());
        return ResponseEntity.created(url).build();
    }

    @GetMapping("{id}")
    public ResponseEntity<ResultadoPesquisaLivroDTO> obterDetalhes(@PathVariable String id){
        return service.obterPorId(UUID.fromString(id))
                .map(livro -> ResponseEntity.ok(mapper.toDTO(livro)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
```

---

## 14. Tratamento global de exceções

`@RestControllerAdvice` intercepta exceções de **qualquer controller**, retornando JSON padronizado.

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public ErroResposta handleMethodArgumentNotValidException(MethodArgumentNotValidException e){
        List<FieldError> fieldErrors = e.getFieldErrors();
        List<ErroCampo> listaErros = fieldErrors.stream()
                .map(fe -> new ErroCampo(fe.getField(), fe.getDefaultMessage()))
                .collect(Collectors.toList());
        return new ErroResposta(HttpStatus.UNPROCESSABLE_ENTITY.value(), "Erro de validacao", listaErros);
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(RegistroDuplicadoException.class)
    public ErroResposta handleRegistroDuplicadoException(RegistroDuplicadoException e) {
        return ErroResposta.conflito(e.getMessage());
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(NaoPermitidoException.class)
    public ErroResposta handleNaoPermitidoException(NaoPermitidoException e) {
        return ErroResposta.conflito(e.getMessage());
    }

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(RuntimeException.class)
    public ErroResposta handleNaoTratadosException(RuntimeException e) {
        return new ErroResposta(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Erro Inesperado", List.of());
    }
}
```

**Cobertura:**

| Exceção | Status HTTP | Cenário |
|---------|-------------|---------|
| `MethodArgumentNotValidException` | 422 | falha de Bean Validation |
| `RegistroDuplicadoException` | 409 | autor duplicado |
| `NaoPermitidoException` | 409 | regra de negócio bloqueia ação |
| `RuntimeException` (fallback) | 500 | erro inesperado — não vaza stacktrace ao cliente |

Exceções de domínio:

```java
public class NaoPermitidoException extends RuntimeException {
    public NaoPermitidoException(String message) { super(message); }
}

public class RegistroDuplicadoException extends RuntimeException {
    public RegistroDuplicadoException(String message) { super(message); }
}
```

---

## 15. Transações

`@Transactional` controla **commit/rollback**. Em caso de `RuntimeException`, ocorre rollback automático.

```java
@Service
public class TransacaoService {

    @Autowired AutorRepository autorRepository;
    @Autowired LivroRepository livroRepository;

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
        var livro = livroRepository.findById(UUID.fromString("29b4ad82-...")).orElse(null);
        livro.setDataPublicacao(LocalDate.of(2020, 1, 1));
        // sem .save() — o dirty checking do Hibernate detecta a mudança e atualiza no commit
    }
}
```

**Conceitos centrais:**

- **Atomicidade**: as duas operações (`save autor` + `save livro`) ou ambas persistem ou nenhuma persiste.
- **Estado gerenciado** (managed state): entidades carregadas dentro de uma transação são monitoradas pelo Persistence Context. Alterações nelas são detectadas automaticamente no commit (**dirty checking**) — não é necessário chamar `save()`.

---

## 16. Consultas avançadas

### 16.1 Query Methods (derivação de nome)

Spring Data analisa o nome do método e gera a query:

```java
List<Livro> findByTitulo(String titulo);
List<Livro> findByTituloAndPreco(String titulo, BigDecimal preco);
boolean existsByAutor(Autor autor);
```

### 16.2 JPQL com `@Query`

```java
@Query(" select l from Livro as l order by l.titulo ")
List<Livro> listarLivrosPorTitulo();

@Query(" select l from Livro l where l.genero = :genero ")
List<Livro> findByGenero(@Param("genero") GeneroLivro genero);
```

### 16.3 Update/Delete com `@Modifying`

```java
@Modifying
@Transactional
@Query(" delete from Livro where genero = ?1 ")
void deleteByGenero(GeneroLivro generoLivro);
```

### 16.4 Query by Example

Útil para filtros dinâmicos sem montar JPQL:

```java
ExampleMatcher matcher = ExampleMatcher.matching()
    .withIgnorePaths("id", "dataNascimento")
    .withIgnoreNullValues()
    .withIgnoreCase()
    .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING);

Example<Autor> example = Example.of(autorProtótipo, matcher);
repository.findAll(example);
```

---

## 17. Testes

### 17.1 `@SpringBootTest`

Carrega o **contexto inteiro** da aplicação — útil para integração com banco real.

```java
@SpringBootTest
public class AutorRepositoryTest {

    @Autowired AutorRepository autorRepository;
    @Autowired LivroRepository livroRepository;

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
    public void salvarComLivrosTest(){
        Autor autor = new Autor();
        autor.setNome("Tolstoi");
        autor.setNacionalidade("Russo");
        autor.setDataNascimento(LocalDate.of(1880, 1, 1));

        Livro livro1 = new Livro();
        livro1.setIsbn("12345-12345");
        livro1.setPreco(BigDecimal.valueOf(100));
        livro1.setGenero(GeneroLivro.ROMANCE);
        livro1.setTitulo("Guerra e paz");
        livro1.setDataPublicacao(LocalDate.of(1999, 1, 1));
        livro1.setAutor(autor);

        autor.setLivros(new ArrayList<>());
        autor.getLivros().add(livro1);

        autorRepository.save(autor);
        livroRepository.saveAll(autor.getLivros());
    }
}
```

### 17.2 Testando consultas customizadas

```java
@Test
public void listarPorGeneroTest(){
    var result = livroRepository.findByGenero(GeneroLivro.ROMANCE);
    result.forEach(System.out::println);
}

@Test
public void deletePorGeneroTest(){
    livroRepository.deleteByGenero(GeneroLivro.CIENCIA);
}
```

### 17.3 Testando transações

```java
@SpringBootTest
public class TransacaoTest {
    @Autowired TransacaoService transacaoService;

    @Test
    void transacaoSimples(){ transacaoService.executar(); }

    @Test
    void managedStateTest(){ transacaoService.managedState(); }
}
```

> **Boa prática**: usar perfis específicos de teste (`application-test.yml`) e/ou banco H2 em memória, evitando poluir o banco de desenvolvimento. Considere também `@DataJpaTest` quando só precisar da camada JPA.

---

## 18. Exercícios práticos

Para fixar os conceitos, implemente os seguintes incrementos no projeto:

1. **Buscas em livros**: adicione um endpoint `GET /livros` aceitando filtros opcionais por `isbn`, `titulo`, `genero`, `ano-publicacao`, `nome-autor`. Use Specifications JPA ou Query by Example.
2. **Paginação e ordenação**: adicione `Pageable` aos métodos do repositório de livros e retorne `Page<ResultadoPesquisaLivroDTO>`.
3. **Atualização de livro**: implemente `PUT /livros/{id}` com validações (não permitir mudança do `idAutor` para um autor inexistente).
4. **Soft delete**: adicione um campo `excluido` em `Livro`, sobrescreva a query padrão para filtrar registros excluídos e reescreva o `delete` como `update`.
5. **Migrations**: adicione Flyway ou Liquibase e remova a dependência de criação manual do schema.
6. **Documentação**: integre `springdoc-openapi-starter-webmvc-ui` para gerar Swagger UI automaticamente.
7. **Testes unitários**: escreva testes de `AutorService` mockando `AutorRepository` com Mockito.
8. **Cache**: cache o resultado de `obterPorId` com `@Cacheable`.
9. **Tratamento de mais erros**: trate `DataIntegrityViolationException` e `IllegalArgumentException` no handler global.
10. **Segurança**: adicione `spring-boot-starter-security` e proteja as rotas de modificação com Basic Auth ou JWT.

---

## Referências rápidas dos endpoints

| Método | URL | Descrição | Status |
|--------|-----|-----------|--------|
| POST | `/autores` | Cadastra autor | 201 |
| GET | `/autores/{id}` | Detalhes do autor | 200 / 404 |
| GET | `/autores?nome=&nacionalidade=` | Pesquisa | 200 |
| PUT | `/autores/{id}` | Atualiza | 204 / 404 |
| DELETE | `/autores/{id}` | Remove | 204 / 404 / 409 |
| POST | `/livros` | Cadastra livro | 201 |
| GET | `/livros/{id}` | Detalhes do livro | 200 / 404 |

---

## Mapa mental do fluxo de uma requisição

```
HTTP Request
    │
    ▼
Controller (Spring MVC)            ←── @Valid aciona Bean Validation
    │                                   ↳ falha → MethodArgumentNotValidException
    ▼                                       ↳ tratada por GlobalExceptionHandler
Mapper (MapStruct) → Entity
    │
    ▼
Service                            ←── regras de negócio (validator)
    │
    ▼
Repository (Spring Data JPA)
    │
    ▼
Hibernate → SQL → PostgreSQL (HikariCP pool)
```

---

**Bom estudo!** Este curso cobre os fundamentos da Library API. Use os exercícios como ponte para tópicos avançados (Specifications, Security, Cache, Observability).
