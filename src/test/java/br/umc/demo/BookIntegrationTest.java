package br.umc.demo;

import br.umc.demo.dto.AuthResponse;
import br.umc.demo.dto.BookRequest;
import br.umc.demo.dto.BookResponse;
import br.umc.demo.dto.LoginRequest;
import br.umc.demo.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BookIntegrationTest {

    @LocalServerPort
    private int port;

    private RestClient client;
    private String tokenAdmin;
    private String tokenUser;

    @BeforeEach
    void autenticar() {
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> {})
                .build();

        LoginRequest loginAdmin = new LoginRequest();
        loginAdmin.setEmail("admin@biblioteca.com");
        loginAdmin.setPassword("Admin@123");
        tokenAdmin = client.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(loginAdmin)
                .retrieve()
                .toEntity(AuthResponse.class)
                .getBody().getToken();

        RegisterRequest reg = new RegisterRequest();
        reg.setFullName("Usuario Book Test");
        reg.setEmail("user.book." + System.nanoTime() + "@test.com");
        reg.setPhone("11900000003");
        reg.setPassword("Senha@Book1");
        tokenUser = client.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(reg)
                .retrieve()
                .toEntity(AuthResponse.class)
                .getBody().getToken();
    }

    // GET /api/books

    @Test
    void listBooks_userAutenticado_deveRetornar200() {
        ResponseEntity<Void> response = client.get().uri("/api/books")
                .header("Authorization", "Bearer " + tokenUser)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void listBooks_adminAutenticado_deveRetornar200() {
        ResponseEntity<Void> response = client.get().uri("/api/books")
                .header("Authorization", "Bearer " + tokenAdmin)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // GET /api/books/{id}

    @Test
    void getBook_comIdExistente_deveRetornar200ComDados() {
        long ts = System.nanoTime();
        Long id = criarLivro("Livro Busca " + ts, "ISBN-" + ts);

        ResponseEntity<BookResponse> response = client.get().uri("/api/books/" + id)
                .header("Authorization", "Bearer " + tokenAdmin)
                .retrieve()
                .toEntity(BookResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getId()).isEqualTo(id);
    }

    @Test
    void getBook_comIdInexistente_deveRetornar404() {
        ResponseEntity<Void> response = client.get().uri("/api/books/99999")
                .header("Authorization", "Bearer " + tokenAdmin)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // POST /api/books


    @Test
    void createBook_comoAdmin_deveRetornar201ComIdETitulo() {
        long ts = System.nanoTime();
        String titulo = "Livro Admin " + ts;
        String isbn   = "ISBN-" + ts;
        BookRequest request = buildBookRequest(titulo, isbn);

        ResponseEntity<BookResponse> response = client.post().uri("/api/books")
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toEntity(BookResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getId()).isNotNull();
        assertThat(response.getBody().getTitle()).isEqualTo(titulo);
        assertThat(response.getBody().getIsbn()).isEqualTo(isbn);
    }

    @Test
    void createBook_comoUser_deveRetornar403() {
        BookRequest request = buildBookRequest("Livro User " + System.nanoTime(),
                                               "ISBN-" + System.nanoTime());

        ResponseEntity<Void> response = client.post().uri("/api/books")
                .header("Authorization", "Bearer " + tokenUser)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // PUT /api/books/{id}

    @Test
    void updateBook_comIdExistente_deveRetornar200ComTituloAtualizado() {
        long ts = System.nanoTime();
        Long id = criarLivro("Titulo Original " + ts, "ISBN-" + ts);

        String novoTitulo = "Titulo Atualizado " + ts;
        BookRequest updateRequest = buildBookRequest(novoTitulo, "ISBN-UP-" + ts);

        ResponseEntity<BookResponse> response = client.put().uri("/api/books/" + id)
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .body(updateRequest)
                .retrieve()
                .toEntity(BookResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getTitle()).isEqualTo(novoTitulo);
    }

    @Test
    void updateBook_comIdInexistente_deveRetornar404() {
        BookRequest request = buildBookRequest("Qualquer " + System.nanoTime(),
                                               "ISBN-" + System.nanoTime());

        ResponseEntity<Void> response = client.put().uri("/api/books/99999")
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // DELETE /api/books/{id}

    @Test
    void deleteBook_comIdExistente_deveRetornar204() {
        Long id = criarLivro("Livro Para Deletar " + System.nanoTime(),
                              "ISBN-" + System.nanoTime());

        ResponseEntity<Void> response = client.delete().uri("/api/books/" + id)
                .header("Authorization", "Bearer " + tokenAdmin)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void deleteBook_comIdInexistente_deveRetornar404() {
        ResponseEntity<Void> response = client.delete().uri("/api/books/99999")
                .header("Authorization", "Bearer " + tokenAdmin)
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }


    private Long criarLivro(String titulo, String isbn) {
        BookRequest request = buildBookRequest(titulo, isbn);
        return client.post().uri("/api/books")
                .header("Authorization", "Bearer " + tokenAdmin)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toEntity(BookResponse.class)
                .getBody().getId();
    }

    private BookRequest buildBookRequest(String title, String isbn) {
        BookRequest r = new BookRequest();
        r.setTitle(title);
        r.setIsbn(isbn);
        return r;
    }
}