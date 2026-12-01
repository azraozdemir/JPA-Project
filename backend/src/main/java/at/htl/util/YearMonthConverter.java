package at.htl.util;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Speichert einen {@link YearMonth} als {@code DATE} mit dem Monatsersten
 * (z. B. 2026-05 → 2026-05-01) und liest ihn wieder als {@link YearMonth}.
 * Wird explizit über {@code @Convert} an den Feldern verwendet.
 */
@Converter
public class YearMonthConverter implements AttributeConverter<YearMonth, LocalDate> {

    @Override
    public LocalDate convertToDatabaseColumn(YearMonth yearMonth) {
        if (yearMonth == null) {
            return null;
        }
        return yearMonth.atDay(1);
    }

    @Override
    public YearMonth convertToEntityAttribute(LocalDate date) {
        if (date == null) {
            return null;
        }
        return YearMonth.from(date);
    }
}
