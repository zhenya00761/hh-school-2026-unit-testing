package ru.hh.school.unittesting.homework;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryManagerTest {

  @Mock
  private NotificationService notificationService;
  @Mock
  private UserService userService;
  private LibraryManager libraryManager;

  @BeforeEach
  void setUp() {
    libraryManager = new LibraryManager(notificationService, userService);
  }

  @Test
  void addNewNotExistentBook(){
    libraryManager.addBook("book1", 1);

    assertEquals(1, libraryManager.getAvailableCopies("book1"));
  }

  @Test
  void addNewExistentBook(){
    libraryManager.addBook("book1", 5);
    libraryManager.addBook("book1", 8);

    assertEquals(13, libraryManager.getAvailableCopies("book1"));
  }

  @Test
  @Disabled("В исходном методе нет проверки на отрицательное количество книг при добавлении," +
      "есть вероятность, что в будщем может произойти ошибка из-за этого")
  void addNewBookWithNegativeCount(){
    libraryManager.addBook("book1", 5);
    libraryManager.addBook("book1", -10);

    assertEquals(5, libraryManager.getAvailableCopies("book1"));
  }

  @Test
  void zeroForNotExistentBookID() {
    assertEquals(0, libraryManager.getAvailableCopies("Garry Potter: 12"));
  }

  @ParameterizedTest
  @CsvSource({
      // Обычные книги и пользователи
      "0,  false, false, 0.00",
      "5,  false, false, 2.50",
      // Только бестселлеры
      "5,  true,  false, 3.75",
      // Только премиум пользователи
      "5,  false, true,  2.00",
      // Бестселлеры + Премиум
      "5,  true,  true,  3.00"
  })

  void calculateDynamicLateFeeShouldCorrectReturnForAllTypesOfBooksAndPersons(
      int overdueDays,
      boolean isBestseller,
      boolean isPremium,
      double exceptedFee
  ) {
    double fee = libraryManager.calculateDynamicLateFee(
        overdueDays,
        isBestseller,
        isPremium
    );

    assertEquals(exceptedFee, fee,
        String.format("Кол-во дней = %d, бестселлер = %s, премиум = %s",
            overdueDays, isBestseller, isPremium));
  }

  @Test
  void throwExceptionForNegativeDaysInCalculateDynamicLateFee() {
    var exception = assertThrows(
        IllegalArgumentException.class,
        () -> libraryManager.calculateDynamicLateFee(-1, true, false)
    );
    assertEquals("Overdue days cannot be negative.", exception.getMessage());
  }

  @Test
  void borrowBookShouldBeTrue() {
    libraryManager.addBook("book", 5);
    when(userService.isUserActive("user")).thenReturn(true);

    boolean result = libraryManager.borrowBook("book", "user");

    assertTrue(result);
    assertEquals(4, libraryManager.getAvailableCopies("book"));
    verify(notificationService).notifyUser("user", "You have borrowed the book: book");
  }

  @Test
  void borrowBookShouldBeFalseByInactiveUser() {
    libraryManager.addBook("book1", 10);
    when(userService.isUserActive("user1")).thenReturn(false);

    boolean borrowBookResult = libraryManager.borrowBook("book1", "user1");

    assertFalse(borrowBookResult);
    assertEquals(10, libraryManager.getAvailableCopies("book1"));
    verify(notificationService).notifyUser("user1", "Your account is not active.");
  }

  @Test
  void borrowBookShouldBeFalseByCountBook(){
    libraryManager.addBook("book1", 0);
    when(userService.isUserActive("user1")).thenReturn(true);

    boolean result = libraryManager.borrowBook("book1", "user1");

    assertFalse(result);
    assertEquals(0, libraryManager.getAvailableCopies("book1"));
    verify(notificationService, never()).notifyUser(anyString(), anyString());
  }

  @Test
  void borrowBookShouldBeFalseByBookNotExist() {
    when(userService.isUserActive("user1")).thenReturn(true);

    boolean result = libraryManager.borrowBook("non-existent", "user1");

    assertFalse(result);
    assertEquals(0, libraryManager.getAvailableCopies("non-existent"));
    verify(notificationService, never()).notifyUser(anyString(), anyString());
  }

  @Test
  void returnBookShouldBeTrue() {
    libraryManager.addBook("book1", 10);
    when(userService.isUserActive("user1")).thenReturn(true);

    libraryManager.borrowBook("book1", "user1");
    boolean result = libraryManager.returnBook("book1", "user1");

    assertTrue(result);
    assertEquals(10, libraryManager.getAvailableCopies("book1"));
    verify(notificationService).notifyUser("user1", "You have returned the book: book1");
  }

  @Test
  void returnBookShouldBeFalseByReturnAnotherUser() {
    libraryManager.addBook("book1", 10);
    when(userService.isUserActive("user1")).thenReturn(true);
    libraryManager.borrowBook("book1", "user1");

    boolean result = libraryManager.returnBook("book1", "user2");

    assertFalse(result);
    assertEquals(9, libraryManager.getAvailableCopies("book1"));
    verify(notificationService, never()).notifyUser(eq("user2"), contains("returned"));
  }

  @Test
  void returnBookShouldBeFalseByUserNotBorrowBook() {
    libraryManager.addBook("book1", 10);

    boolean result = libraryManager.returnBook("book1", "user1");

    assertFalse(result);
    assertEquals(10, libraryManager.getAvailableCopies("book1"));
    verify(notificationService, never()).notifyUser(anyString(), anyString());
  }
}
