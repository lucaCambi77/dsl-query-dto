package org.example.query;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

/**
 * The field types a filter request may declare.
 *
 * <p>A filter field must be a {@code List<String>}, so that a request parameter can be repeated
 * to put several conditions on the same field (e.g. {@code ?age=!lt:18&age=lt:65}), a
 * {@code Boolean}, or a nested filter object whose own fields follow the same rule. Any other type
 * is rejected with a {@link QueryFilterException}, instead of being silently ignored.
 */
public enum FilterFieldType {
    LIST,
    BOOLEAN,
    NESTED;

    static final String RULE =
            "filter fields must be List<String>, Boolean or a nested filter object";

    /**
     * @param field a field of a filter request
     * @return the kind of filter field
     * @throws QueryFilterException if the field type is not supported
     */
    public static FilterFieldType of(Field field) {
        Class<?> type = field.getType();

        if (List.class.equals(type)) {
            requireStringElements(field);
            return LIST;
        }
        if (Boolean.class.equals(type)) {
            return BOOLEAN;
        }
        if (isNestedFilterType(type)) {
            return NESTED;
        }
        throw unsupported(field, type.getSimpleName());
    }

    /**
     * @return true for fields that are not filter fields: static fields (e.g. constants) and fields
     * added by the compiler or by tools such as code coverage agents
     */
    public static boolean isIgnored(Field field) {
        return Modifier.isStatic(field.getModifiers()) || field.isSynthetic();
    }

    private static boolean isNestedFilterType(Class<?> type) {
        return !type.isPrimitive()
                && !type.isArray()
                && !type.isEnum()
                && !type.isInterface()
                && !type.getName().startsWith("java.");
    }

    private static void requireStringElements(Field field) {
        Type genericType = field.getGenericType();

        if (genericType instanceof ParameterizedType parameterizedType
                && !String.class.equals(parameterizedType.getActualTypeArguments()[0])) {
            throw unsupported(field, "List<" + parameterizedType.getActualTypeArguments()[0]
                    .getTypeName().replaceAll(".*\\.", "") + ">");
        }
    }

    private static QueryFilterException unsupported(Field field, String typeName) {
        return new QueryFilterException(String.format(
                "Unsupported type %s for filter field %s.%s: %s",
                typeName, field.getDeclaringClass().getSimpleName(), field.getName(), RULE));
    }
}
