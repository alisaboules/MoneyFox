package com.moneyfox.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class StatsPeriodTest {

  // четверг
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

  @Test
  void today() {
    assertEquals(LocalDateTime.of(2026, 12, 10, 0, 0), StatsPeriod.TODAY.start(TODAY));
    assertEquals(LocalDateTime.of(2026, 12, 11, 0, 0), StatsPeriod.TODAY.end(TODAY));
    assertEquals("10.12.2026", StatsPeriod.TODAY.describe(TODAY));
  }

  @Test
  void weekStartsOnMonday() {
    assertEquals(LocalDateTime.of(2026, 12, 7, 0, 0), StatsPeriod.WEEK.start(TODAY));
    assertEquals(LocalDateTime.of(2026, 12, 14, 0, 0), StatsPeriod.WEEK.end(TODAY));
    assertEquals("07.12.2026 – 13.12.2026", StatsPeriod.WEEK.describe(TODAY));
  }

  @Test
  void mondayIsItsOwnWeekStart() {
    LocalDate monday = LocalDate.of(2026, 12, 7);
    assertEquals(monday.atStartOfDay(), StatsPeriod.WEEK.start(monday));
  }

  @Test
  void monthCrossesYearBoundary() {
    assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), StatsPeriod.MONTH.start(TODAY));
    assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), StatsPeriod.MONTH.end(TODAY));
    assertEquals("01.12.2026 – 31.12.2026", StatsPeriod.MONTH.describe(TODAY));
  }

  @Test
  void year() {
    assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), StatsPeriod.YEAR.start(TODAY));
    assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), StatsPeriod.YEAR.end(TODAY));
  }

  @Test
  void leapFebruary() {
    LocalDate day = LocalDate.of(2028, 2, 15);
    assertEquals(LocalDateTime.of(2028, 3, 1, 0, 0), StatsPeriod.MONTH.end(day));
  }
}
