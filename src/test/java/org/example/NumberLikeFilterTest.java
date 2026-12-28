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
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * LIKE on number fields, run against H2: the number is compared as text and * is a wildcard.
 */
@SpringBootTest(classes = Main.class)
@Transactional
class NumberLikeFilterTest {

    @PersistenceContext
    private EntityManager entityManager;

    private final QueryFilterService queryFilterService = new QueryFilterServiceImpl();

    @BeforeEach
    void setUp() {
        entityManager.createQuery("DELETE FROM DoClass").executeUpdate();

        persist("a", 123, new BigDecimal("12.50"));
        persist("b", 1234, new BigDecimal("99.00"));
        persist("c", 456, new BigDecimal("125.00"));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void likeWithWildcard_onLong_matchesPrefix() {
        assertEquals(List.of("a", "b"), idsMatching("longType", "like:123*"));
    }

    @Test
    void likeWithWildcardsOnBothSides_onLong_matchesSubstring() {
        assertEquals(List.of("a", "b"), idsMatching("longType", "like:*23*"));
    }

    @Test
    void likeWithoutWildcard_onLong_matchesExactValue() {
        assertEquals(List.of("a"), idsMatching("longType", "like:123"));
    }

    @Test
    void likeWithPercent_onLong_matchesPrefix() {
        assertEquals(List.of("c"), idsMatching("longType", "like:4%"));
    }

    @Test
    void notLikeWithWildcard_onLong_excludesPrefix() {
        assertEquals(List.of("c"), idsMatching("longType", "!like:123*"));
    }

    @Test
    void likeWithWildcard_onBigDecimal_matchesPrefix() {
        assertEquals(List.of("a", "c"), idsMatching("decimalType", "like:12*"));
    }

    private List<String> idsMatching(String field, String filter) {
        JPAQuery<DoClass> query = new JPAQueryFactory(entityManager).selectFrom(QDoClass.doClass);

        var where = queryFilterService.predicateFrom(
                List.of(new QueryFilter(field, List.of(), filter)), QDoClass.doClass, query,
                List.of());

        return query.where(where).fetch().stream().map(DoClass::getId).sorted().toList();
    }

    private void persist(String id, long longValue, BigDecimal decimalValue) {
        DoClass doClass = new DoClass();
        doClass.setId(id);
        doClass.setLongType(longValue);
        doClass.setDecimalType(decimalValue);
        entityManager.persist(doClass);
    }
}
