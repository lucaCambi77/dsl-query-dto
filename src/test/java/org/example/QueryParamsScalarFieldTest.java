package org.example;

import org.example.query.QueryFilter;
import org.example.query.QueryFilterException;
import org.example.query.QueryParams;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Filter fields must be List&lt;String&gt;, Boolean or a nested filter object. Other types are
 * rejected with a clear error, static and synthetic fields are ignored.
 */
class QueryParamsScalarFieldTest {

    private static final PageRequest PAGE = PageRequest.of(0, 10);

    static class StringFilter {
        private String name = "John";
    }

    static class IntegerFilter {
        private Integer age = 30;
    }

    static class NullStringFilter {
        private String name;
    }

    static class IntegerListFilter {
        private List<Integer> ages = List.of(30);
    }

    static class NestedStringFilter {
        private StringFilter nested = new StringFilter();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static class RawListFilter {
        private List values = new ArrayList(List.of(30));
    }

    static class FilterWithConstant {
        private static final String SOME_CONSTANT = "constant";
        private List<String> name = List.of("John");
    }

    @Test
    void from_withStringField_shouldThrowClearError() {
        QueryFilterException exception = assertThrows(QueryFilterException.class,
                () -> QueryParams.from(new StringFilter(), PAGE, List.of()));

        assertEquals("Unsupported type String for filter field StringFilter.name: "
                        + "filter fields must be List<String>, Boolean or a nested filter object",
                exception.getMessage());
    }

    @Test
    void from_withIntegerField_shouldThrowClearError() {
        QueryFilterException exception = assertThrows(QueryFilterException.class,
                () -> QueryParams.from(new IntegerFilter(), PAGE, List.of()));

        assertEquals("Unsupported type Integer for filter field IntegerFilter.age: "
                        + "filter fields must be List<String>, Boolean or a nested filter object",
                exception.getMessage());
    }

    @Test
    void from_withNullStringField_shouldStillThrow() {
        assertThrows(QueryFilterException.class,
                () -> QueryParams.from(new NullStringFilter(), PAGE, List.of()));
    }

    @Test
    void from_withListOfIntegers_shouldThrowClearError() {
        QueryFilterException exception = assertThrows(QueryFilterException.class,
                () -> QueryParams.from(new IntegerListFilter(), PAGE, List.of()));

        assertEquals("Unsupported type List<Integer> for filter field IntegerListFilter.ages: "
                        + "filter fields must be List<String>, Boolean or a nested filter object",
                exception.getMessage());
    }

    @Test
    void from_withRawListOfIntegers_shouldThrowClearError() {
        QueryFilterException exception = assertThrows(QueryFilterException.class,
                () -> QueryParams.from(new RawListFilter(), PAGE, List.of()));

        assertEquals("Filter field RawListFilter.values contains a Integer value: "
                        + "filter fields must be List<String>, Boolean or a nested filter object",
                exception.getMessage());
    }

    @Test
    void from_withStringFieldInNestedObject_shouldThrowClearError() {
        QueryFilterException exception = assertThrows(QueryFilterException.class,
                () -> QueryParams.from(new NestedStringFilter(), PAGE, List.of()));

        assertEquals("Unsupported type String for filter field StringFilter.name: "
                        + "filter fields must be List<String>, Boolean or a nested filter object",
                exception.getMessage());
    }

    @Test
    void from_withStaticConstant_shouldIgnoreIt() {
        QueryParams params = QueryParams.from(new FilterWithConstant(), PAGE, List.of());

        assertEquals(List.of(new QueryFilter("name", List.of(), "John")), params.queryFilter());
    }
}
