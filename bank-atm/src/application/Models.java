package application;

import java.math.BigDecimal;
import java.time.LocalDateTime;

record Account(int id, String number, String name, BigDecimal balance) {}
enum Kind { DEPOSIT, WITHDRAWAL }
record Entry(long id, LocalDateTime time, Kind kind, BigDecimal amount, BigDecimal balance) {}
