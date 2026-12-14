package com.finbank;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Transaction(long id, long accountId, String type, BigDecimal amount,
                          BigDecimal balanceAfter, String description, LocalDateTime createdAt) { }