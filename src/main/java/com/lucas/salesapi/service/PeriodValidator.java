package com.lucas.salesapi.service;

import com.lucas.salesapi.exception.BusinessException;
import java.time.LocalDate;

final class PeriodValidator {

    private PeriodValidator() {
    }

    /** Aceita período aberto: só compara quando as duas datas foram informadas. */
    static void validate(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException("A data final deve ser maior ou igual a data inicial.");
        }
    }
}
