package org.example;

import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.example.dos.DoClass;
import org.example.dos.QDoClass;
import org.example.query.QueryFilter;
import org.example.query.service.QueryFilterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Date filters run against H2. A date value stands for the whole day, a date-time value for the
 * whole second, and every operator applies to that interval.
 */
@SpringBootTest(classes = Main.class)
@Transactional
class DateFilterTest {

    @PersistenceContext
    private EntityManager entityManager;

    private final QueryFilterService queryFilterService = new QueryFilterServiceImpl();

    @BeforeEach
    void setUp() {
        entityManager.createQuery("DELETE FROM DoClass").executeUpdate();

        persist("a", LocalDateTime.of(2024, 1, 1, 0, 0, 0));
        persist("b", LocalDateTime.of(2024, 1, 1, 23, 59, 59, 500_000_000));
        persist("c", LocalDateTime.of(2024, 1, 2, 10, 0, 0));
        persist("d", LocalDateTime.of(2023, 12, 31, 23, 59, 59));

        entityManager.flush();
        entityManager.clear();
    }

    @ParameterizedTest(name = "{0} {1} -> {2}")
    @CsvSource(delimiter = '|', value = {
            // date-only values on date-time fields: the value is the whole day
            "localDateTimeType | 2024-01-01                        | a b",
            "localDateTimeType | !eq:2024-01-01                    | c d",
            "localDateTimeType | gt:2024-01-01                     | c",
            "localDateTimeType | !gt:2024-01-01                    | a b d",
            "localDateTimeType | lt:2024-01-01                     | d",
            "localDateTimeType | !lt:2024-01-01                    | a b c",
            "localDateTimeType | between:2023-12-31,2024-01-01     | a b d",
            "localDateTimeType | between:2024-01-01,2024-01-02     | a b c",
            "localDateTimeType | !between:2024-01-01,2024-01-01    | c d",
            "localDateTimeType | in:2023-12-31,2024-01-02          | c d",
            "localDateTimeType | !in:2024-01-01                    | c d",
            // date-time values: the value is the whole second
            "localDateTimeType | 2024-01-01 23:59:59               | b",
            "localDateTimeType | gt:2024-01-01 23:59:59            | c",
            "localDateTimeType | !gt:2024-01-01 23:59:59           | a b d",
            "localDateTimeType | lt:2024-01-01 00:00:00            | d",
            "localDateTimeType | !lt:2024-01-01 00:00:00           | a b c",
            "localDateTimeType | between:2024-01-01 00:00:00,2024-01-01 23:59:59 | a b",
            "localDateTimeType | in:2024-01-01 00:00:00,2024-01-02 10:00:00      | a c",
            // java.util.Date fields behave the same
            "dateType          | 2024-01-01                        | a b",
            "dateType          | gt:2024-01-01                     | c",
            "dateType          | !gt:2024-01-01                    | a b d",
            "dateType          | between:2024-01-01,2024-01-02     | a b c",
            "dateType          | gt:2024-01-01 23:59:59            | c",
            "dateType          | in:2023-12-31,2024-01-02          | c d",
            // LocalDate fields
            "localDateType     | 2024-01-01                        | a b",
            "localDateType     | gt:2024-01-01                     | c",
            "localDateType     | !gt:2024-01-01                    | a b d",
            "localDateType     | lt:2024-01-01                     | d",
            "localDateType     | !lt:2024-01-01                    | a b c",
            "localDateType     | between:2024-01-01,2024-01-02     | a b c",
            "localDateType     | !in:2024-01-01,2024-01-02         | d",
    })
    void filtersByInterval(String field, String filter, String expectedIds) {
        assertEquals(Arrays.asList(expectedIds.split(" ")), idsMatching(field, filter));
    }

    private List<String> idsMatching(String field, String filter) {
        JPAQuery<DoClass> query = new JPAQueryFactory(entityManager).selectFrom(QDoClass.doClass);

        var where = queryFilterService.predicateFrom(
                List.of(new QueryFilter(field, List.of(), filter)), QDoClass.doClass, query,
                List.of());

        return query.where(where).fetch().stream().map(DoClass::getId).sorted().toList();
    }

    private void persist(String id, LocalDateTime dateTime) {
        DoClass doClass = new DoClass();
        doClass.setId(id);
        doClass.setLocalDateTimeType(dateTime);
        doClass.setDateType(Timestamp.valueOf(dateTime));
        doClass.setLocalDateType(dateTime.toLocalDate());
        entityManager.persist(doClass);
    }
}
