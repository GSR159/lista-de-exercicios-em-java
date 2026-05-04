package br.umc.demo.service;

import br.umc.demo.dto.BookRequest;
import br.umc.demo.dto.BookResponse;
import br.umc.demo.entity.Author;
import br.umc.demo.entity.Book;
import br.umc.demo.repository.AuthorRepository;
import br.umc.demo.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private AuthorRepository authorRepository;

    @InjectMocks
    private BookService bookService;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
    }

    // getBook

    @Test
    void shouldReturnBookWhenIdExists() {
        Book book = new Book();
        book.setId(1L);
        book.setTitle("Teste");
        book.setAuthors(List.of());

        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        BookResponse result = bookService.getBook(1L);

        assertEquals("Teste", result.getTitle());
    }

    @Test
    void shouldThrowWhenGettingNonExistingBook() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> bookService.getBook(99L));
    }

    // listBooks

    @Test
    void shouldReturnAllBooks() {
        Book book1 = new Book();
        book1.setId(1L);
        book1.setTitle("Livro A");
        book1.setAuthors(List.of());

        Book book2 = new Book();
        book2.setId(2L);
        book2.setTitle("Livro B");
        book2.setAuthors(List.of());

        when(bookRepository.findAll()).thenReturn(List.of(book1, book2));

        List<BookResponse> result = bookService.listBooks();

        assertEquals(2, result.size());
        assertEquals("Livro A", result.get(0).getTitle());
        assertEquals("Livro B", result.get(1).getTitle());
    }

    @Test
    void shouldReturnEmptyListWhenNoBooksExist() {
        when(bookRepository.findAll()).thenReturn(List.of());

        List<BookResponse> result = bookService.listBooks();

        assertTrue(result.isEmpty());
    }

    // createBook

    @Test
    void shouldCreateBook() {
        Book savedBook = new Book();
        savedBook.setId(1L);
        savedBook.setTitle("Harry Potter - Pedra Filosofal");
        savedBook.setAuthors(List.of());

        when(bookRepository.save(any(Book.class))).thenReturn(savedBook);

        BookRequest request = new BookRequest();
        request.setTitle("Harry Potter - Pedra Filosofal");

        BookResponse result = bookService.createBook(request);

        assertEquals("Harry Potter - Pedra Filosofal", result.getTitle());
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void shouldCreateBookWithAuthors() {
        Author author = new Author("J.K. Rowling");
        author.setId(1L);

        Book savedBook = new Book();
        savedBook.setId(1L);
        savedBook.setTitle("Harry Potter");
        savedBook.setAuthors(List.of(author));

        when(authorRepository.findAllById(List.of(1L))).thenReturn(List.of(author));
        when(bookRepository.save(any(Book.class))).thenReturn(savedBook);

        BookRequest request = new BookRequest();
        request.setTitle("Harry Potter");
        request.setAuthorIds(List.of(1L));

        BookResponse result = bookService.createBook(request);

        assertEquals("Harry Potter", result.getTitle());
        assertEquals(1, result.getAuthors().size());
        assertEquals("J.K. Rowling", result.getAuthors().get(0).getName());
    }

    // updateBook

    @Test
    void shouldUpdateBookWhenExists() {
        Book existingBook = new Book();
        existingBook.setId(1L);
        existingBook.setTitle("Título Antigo");
        existingBook.setAuthors(List.of());

        Book updatedBook = new Book();
        updatedBook.setId(1L);
        updatedBook.setTitle("Título Novo");
        updatedBook.setAuthors(List.of());

        when(bookRepository.findById(1L)).thenReturn(Optional.of(existingBook));
        when(bookRepository.save(any(Book.class))).thenReturn(updatedBook);

        BookRequest request = new BookRequest();
        request.setTitle("Título Novo");

        BookResponse result = bookService.updateBook(1L, request);

        assertEquals("Título Novo", result.getTitle());
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void shouldThrowWhenUpdatingNonExistingBook() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        BookRequest request = new BookRequest();
        request.setTitle("Qualquer Título");

        assertThrows(ResponseStatusException.class, () -> bookService.updateBook(99L, request));
    }

    
    // deleteBook

    @Test
    void shouldDeleteBookWhenExists() {
        when(bookRepository.existsById(1L)).thenReturn(true);

        bookService.deleteBook(1L);

        verify(bookRepository).deleteById(1L);
    }

    @Test
    void shouldThrowWhenDeletingNonExistingBook() {
        when(bookRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> bookService.deleteBook(99L));
    }
}