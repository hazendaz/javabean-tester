/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import com.codebox.enums.LoadData;
import com.codebox.enums.LoadType;
import com.codebox.instance.ClassInstance;
import com.codebox.instance.ConstructorInstance;

import java.lang.invoke.MethodType;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;
import java.util.function.Supplier;

import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;

import org.junit.jupiter.api.Assertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Value Builder Builds values from given type.
 */
@Data
public class ValueBuilder {

    /** The Constant Logger. */
    private static final Logger logger = LoggerFactory.getLogger(ValueBuilder.class);

    /** The type suppliers. */
    @Getter(AccessLevel.NONE)
    private final Map<Class<?>, Supplier<?>> typeSuppliers;

    /** Fallbacks for unsupported types. */
    @Getter(AccessLevel.NONE)
    private final List<Function<Class<?>, ? extends Optional<?>>> valueProviders;

    /** Types already being populated on this branch. */
    @Getter(AccessLevel.NONE)
    private final Set<Class<?>> ancestors;

    /**
     * Identity-based samples can only be reused for the same set of excluded properties.
     *
     * @param type
     *            the type
     * @param skipped
     *            the skipped
     */
    record SampleKey(Class<?> type, Set<String> skipped) {
    }

    /** Generated children that inherit Object.equals, shared for one equality comparison. */
    @Getter(AccessLevel.NONE)
    private final Map<SampleKey, Object> identityValues;

    /** The load data. */
    private LoadData loadData;

    /**
     * Instantiates a new value builder.
     */
    public ValueBuilder() {
        this(new HashMap<>(), Collections.emptySet(), null, List.of());
    }

    /**
     * Instantiates a new value builder.
     *
     * @param typeSuppliers
     *            the type suppliers
     * @param ancestors
     *            types already on the current path
     * @param identityValues
     *            shared samples for equality checks, or null for independent generation
     * @param valueProviders
     *            ordered fallbacks for unsupported types
     */
    ValueBuilder(final Map<Class<?>, Supplier<?>> typeSuppliers, final Set<Class<?>> ancestors,
            final Map<SampleKey, Object> identityValues,
            final List<Function<Class<?>, ? extends Optional<?>>> valueProviders) {
        this.typeSuppliers = typeSuppliers;
        this.valueProviders = valueProviders;
        this.ancestors = ancestors;
        this.identityValues = identityValues;
    }

    /**
     * Uses identity equality.
     *
     * @param type
     *            the type
     *
     * @return true, if successful
     */
    private static boolean usesIdentityEquality(final Class<?> type) {
        try {
            return type.getMethod("equals", Object.class).getDeclaringClass() == Object.class;
        } catch (final NoSuchMethodException e) {
            return false;
        }
    }

    /**
     * Validate each sample before reflection unboxes it or passes it to the bean.
     *
     * @param supplier
     *            the selected supplier
     * @param type
     *            the declared target type
     * @param target
     *            the property or type being populated
     *
     * @return the supplied sample
     */
    static Object suppliedValue(final Supplier<?> supplier, final Class<?> type, final String target) {
        final Object value = supplier.get();
        final Class<?> expected = type.isPrimitive() ? MethodType.methodType(type).wrap().returnType() : type;
        if (value == null ? type.isPrimitive() : !expected.isInstance(value)) {
            final String actual = value == null ? "null" : value.getClass().getTypeName();
            Assertions.fail(
                    "Invalid supplier value for " + target + ": expected " + type.getTypeName() + " but got " + actual);
        }
        return value;
    }

    /**
     * Builds the value.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param loadType
     *            the load type
     *
     * @return the object
     */
    public <T> Object buildValue(final Class<T> clazz, final LoadType loadType) {
        return this.buildValue(clazz, loadType, Set.of());
    }

    /**
     * Build value.
     *
     * @param <T>
     *            the t
     * @param clazz
     *            the clazz
     * @param loadType
     *            the load type
     * @param skipped
     *            the skipped
     *
     * @return the object
     */
    <T> Object buildValue(final Class<T> clazz, final LoadType loadType, final Set<String> skipped) {
        final Supplier<?> supplier = this.typeSuppliers.get(clazz);
        if (supplier != null) {
            return suppliedValue(supplier, clazz, "type " + clazz.getTypeName());
        }
        if (loadType == LoadType.NULL_DATA) {
            return ValueBuilder.setNullValues(clazz);
        }
        // Next check for a no-arg constructor
        final Constructor<?>[] ctrs = clazz.getConstructors();
        for (final Constructor<?> ctr : ctrs) {
            if (ctr.getParameterCount() == 0 && clazz != String.class && !Modifier.isAbstract(clazz.getModifiers())) {
                if (this.loadData == LoadData.ON && !this.ancestors.contains(clazz)) {
                    final SampleKey key = new SampleKey(clazz, skipped);
                    if (this.identityValues != null && this.identityValues.containsKey(key)) {
                        return this.identityValues.get(key);
                    }
                    final JavaBeanTesterWorker<T, Object> beanTesterWorker = new JavaBeanTesterWorker<>(clazz);
                    beanTesterWorker.getSkipThese().addAll(skipped);
                    beanTesterWorker.setIdentityValues(this.identityValues);
                    beanTesterWorker.getAncestors().addAll(this.ancestors);
                    beanTesterWorker.getTypeSuppliers().putAll(this.typeSuppliers);
                    beanTesterWorker.getValueProviders().addAll(this.valueProviders);
                    beanTesterWorker.setLoadData(this.loadData);
                    final T nested = new ClassInstance<T>(this).newInstance(clazz);
                    beanTesterWorker.getterSetterTests(nested);
                    if (this.identityValues != null && usesIdentityEquality(clazz)) {
                        this.identityValues.put(key, nested);
                    }
                    return nested;
                }
                // The class has a no-arg constructor, so just call it (e.g. String, Date, etc.)
                return ConstructorInstance.newInstance(ctr);
            }
        }

        // Specific rules for common classes
        final Object returnObject = loadType == LoadType.ALTERNATE_DATA ? ValueBuilder.setAlternateValues(clazz)
                : ValueBuilder.setStandardValues(clazz);
        if (returnObject != null) {
            return returnObject;
        }

        if (clazz.isAssignableFrom(BigDecimal.class)) {
            return BigDecimal.ONE;
        }

        if (clazz.isAssignableFrom(UUID.class)) {
            return UUID.fromString("00000000-0000-0000-0000-000123456789");
        }

        if (clazz.isAssignableFrom(Instant.class)) {
            return Instant.ofEpochSecond(1L);
        }

        if (clazz.isAssignableFrom(List.class)) {
            return new ArrayList<>();
        }

        if (clazz.isAssignableFrom(Map.class)) {
            return new HashMap<>();
        }

        if (clazz.isAssignableFrom(ConcurrentMap.class)) {
            return new ConcurrentHashMap<>();
        }

        if (clazz.isAssignableFrom(Set.class)) {
            return new TreeSet<>();
        }

        if (clazz.isAssignableFrom(LocalDate.class)) {
            return LocalDate.now();
        }

        if (clazz.isAssignableFrom(LocalDateTime.class)) {
            return LocalDateTime.of(2000, 10, 1, 0, 0);
        }

        if (clazz.isAssignableFrom(LocalTime.class)) {
            return LocalTime.of(0, 0);
        }

        if (clazz.isAssignableFrom(OffsetDateTime.class)) {
            return OffsetDateTime.of(2000, 10, 1, 0, 0, 0, 0, ZoneOffset.MIN);
        }

        if (clazz.isAssignableFrom(ZonedDateTime.class)) {
            return ZonedDateTime.of(LocalDateTime.of(2020, 11, 16, 10, 26, 00, 01), ZoneId.of("UTC"));
        }

        if (clazz == Logger.class) {
            return LoggerFactory.getLogger(clazz);
        }

        if (clazz.isEnum() && clazz.getEnumConstants().length > 0) {
            return clazz.getEnumConstants()[0];
        }

        for (final Function<Class<?>, ? extends Optional<?>> provider : this.valueProviders) {
            final Optional<?> sample = provider.apply(clazz);
            if (sample == null) {
                Assertions.fail(
                        "Value provider for " + clazz.getTypeName() + " returned null. Use Optional.empty() to defer.");
            }
            if (sample.isPresent()) {
                return suppliedValue(sample::get, clazz, "value provider for " + clazz.getTypeName());
            }
        }

        ValueBuilder.logger.warn("Unable to build value for class '{}'. Register a value supplier or provider.",
                clazz.getName());
        return null;
    }

    /**
     * Set using alternate test values.
     *
     * @param <T>
     *            the type parameter associated with the class under test.
     * @param clazz
     *            the class under test.
     *
     * @return Object the Object to use for test.
     */
    static <T> Object setAlternateValues(final Class<T> clazz) {
        return ValueBuilder.setValues(clazz, "ALT_VALUE", 1, Boolean.FALSE, Integer.valueOf(2), Long.valueOf(2),
                Double.valueOf(2.0), Float.valueOf(2.0F), Character.valueOf('N'), Byte.valueOf((byte) 2),
                Short.valueOf((short) 2));
    }

    /**
     * Set using null test values.
     *
     * @param <T>
     *            the type parameter associated with the class under test.
     * @param clazz
     *            the class under test.
     *
     * @return Object the Object to use for test.
     */
    private static <T> Object setNullValues(final Class<T> clazz) {
        return ValueBuilder.setValues(clazz, null, 0, null, null, null, null, null, null, null, null);
    }

    /**
     * Set using standard test values.
     *
     * @param <T>
     *            the type parameter associated with the class under test.
     * @param clazz
     *            the class under test.
     *
     * @return Object the Object to use for test.
     */
    private static <T> Object setStandardValues(final Class<T> clazz) {
        return ValueBuilder.setValues(clazz, "TEST_VALUE", 1, Boolean.TRUE, Integer.valueOf(1), Long.valueOf(1),
                Double.valueOf(1.0), Float.valueOf(1.0F), Character.valueOf('Y'), Byte.valueOf((byte) 1),
                Short.valueOf((short) 1));
    }

    /**
     * Set Values for object.
     *
     * @param <T>
     *            the type parameter associated with the class under test.
     * @param clazz
     *            the class instance under test.
     * @param string
     *            value of string object.
     * @param arrayLength
     *            amount of array objects to create.
     * @param booleanValue
     *            value of boolean object.
     * @param integerValue
     *            value of integer object.
     * @param longValue
     *            value of long object.
     * @param doubleValue
     *            value of double object.
     * @param floatValue
     *            value of float object.
     * @param characterValue
     *            value of character object.
     * @param byteValue
     *            value of character object.
     * @param shortValue
     *            the short value
     *
     * @return Object value determined by input class. If not found, returns null.
     */
    private static <T> Object setValues(final Class<T> clazz, final String string, final int arrayLength,
            final Boolean booleanValue, final Integer integerValue, final Long longValue, final Double doubleValue,
            final Float floatValue, final Character characterValue, final Byte byteValue, final Short shortValue) {
        if (clazz == String.class) {
            return string;
        }
        if (clazz.isArray()) {
            return Array.newInstance(clazz.getComponentType(), arrayLength);
        }
        if (clazz == boolean.class || clazz == Boolean.class) {
            return ValueBuilder.initializeBoolean(clazz, booleanValue);
        }
        if (clazz == int.class || clazz == Integer.class) {
            return ValueBuilder.initializeInteger(clazz, integerValue);
        }
        if (clazz == long.class || clazz == Long.class) {
            return ValueBuilder.initializeLong(clazz, longValue);
        }
        if (clazz == double.class || clazz == Double.class) {
            return ValueBuilder.initializeDouble(clazz, doubleValue);
        }
        if (clazz == float.class || clazz == Float.class) {
            return ValueBuilder.initializeFloat(clazz, floatValue);
        }
        if (clazz == char.class || clazz == Character.class) {
            return ValueBuilder.initializeCharacter(clazz, characterValue);
        }
        if (clazz == byte.class || clazz == Byte.class) {
            return ValueBuilder.initializeByte(clazz, byteValue);
        }
        if (clazz == short.class || clazz == Short.class) {
            return ValueBuilder.initializeShort(clazz, shortValue);
        }
        return null;
    }

    /**
     * Initialize boolean.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param booleanValue
     *            the boolean value
     *
     * @return the object
     */
    private static <T> Object initializeBoolean(final Class<T> clazz, final Boolean booleanValue) {
        if (clazz == boolean.class && booleanValue == null) {
            return Boolean.FALSE;
        }
        return booleanValue;
    }

    /**
     * Initialize integer.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param integerValue
     *            the integer value
     *
     * @return the object
     */
    private static <T> Object initializeInteger(final Class<T> clazz, final Integer integerValue) {
        if (clazz == int.class && integerValue == null) {
            return Integer.valueOf(-1);
        }
        return integerValue;
    }

    /**
     * Initialize long.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param longValue
     *            the long value
     *
     * @return the object
     */
    private static <T> Object initializeLong(final Class<T> clazz, final Long longValue) {
        if (clazz == long.class && longValue == null) {
            return Long.valueOf(-1);
        }
        return longValue;
    }

    /**
     * Initialize double.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param doubleValue
     *            the double value
     *
     * @return the object
     */
    private static <T> Object initializeDouble(final Class<T> clazz, final Double doubleValue) {
        if (clazz == double.class && doubleValue == null) {
            return Double.valueOf(-1.0);
        }
        return doubleValue;
    }

    /**
     * Initialize float.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param floatValue
     *            the float value
     *
     * @return the object
     */
    private static <T> Object initializeFloat(final Class<T> clazz, final Float floatValue) {
        if (clazz == float.class && floatValue == null) {
            return Float.valueOf(-1.0F);
        }
        return floatValue;
    }

    /**
     * Initialize character.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param characterValue
     *            the character value
     *
     * @return the object
     */
    private static <T> Object initializeCharacter(final Class<T> clazz, final Character characterValue) {
        if (clazz == char.class && characterValue == null) {
            return Character.valueOf('\u0000');
        }
        return characterValue;
    }

    /**
     * Initialize byte.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param byteValue
     *            the byte value
     *
     * @return the object
     */
    private static <T> Object initializeByte(final Class<T> clazz, final Byte byteValue) {
        if (clazz == byte.class && byteValue == null) {
            return Byte.valueOf((byte) -1);
        }
        return byteValue;
    }

    /**
     * Initialize short.
     *
     * @param <T>
     *            the generic type
     * @param clazz
     *            the clazz
     * @param shortValue
     *            the short value
     *
     * @return the object
     */
    private static <T> Object initializeShort(final Class<T> clazz, final Short shortValue) {
        if (clazz == short.class && shortValue == null) {
            return Short.valueOf((short) -1);
        }
        return shortValue;
    }

}
