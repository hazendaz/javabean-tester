/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import com.codebox.enums.CheckClear;
import com.codebox.enums.CheckConstructor;
import com.codebox.enums.CheckEquals;
import com.codebox.enums.CheckSerialize;
import com.codebox.enums.LoadData;
import com.codebox.enums.SkipStrictSerialize;
import com.codebox.instance.ConstructorInstance;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Fluent configuration object returned by {@link JavaBeanTester#builder(Class)}.
 * <p>
 * Configure optional checks by chaining methods such as {@link #checkEquals()}, {@link #checkSerializable()},
 * {@link #loadData()}, or {@link #skip(String...)}, then finish with a terminal method such as {@link #test()},
 * {@link #testInstance(Object)}, {@link #testEquals(Object, Object)}, {@link #testObjectMethods()}, or
 * {@link #testPrivateConstructor()}.
 *
 * @param <T>
 *            the type under test
 * @param <E>
 *            the extension type used for equality-related checks
 */
public class JavaBeanTesterBuilder<T, E> {

    /** The worker. */
    private final JavaBeanTesterWorker<T, E> worker;

    /** Number of runs per terminal method call. */
    private int iterations = 1;

    /**
     * Instantiates a new java bean tester builder.
     *
     * @param clazz
     *            the clazz
     */
    JavaBeanTesterBuilder(final Class<T> clazz) {
        this.worker = new JavaBeanTesterWorker<>(clazz);
    }

    /**
     * Instantiates a new java bean tester builder.
     *
     * @param clazz
     *            the clazz
     * @param extension
     *            the extension
     */
    JavaBeanTesterBuilder(final Class<T> clazz, final Class<E> extension) {
        this.worker = new JavaBeanTesterWorker<>(clazz, extension);
    }

    /**
     * Repeats the selected test, stopping at the first failure. The default is one run. Supplied instances are reused
     * across runs.
     *
     * @param count
     *            number of runs
     *
     * @return this builder
     *
     * @throws IllegalArgumentException
     *             if the count is less than one
     */
    public JavaBeanTesterBuilder<T, E> iterations(final int count) {
        if (count < 1) {
            throw new IllegalArgumentException("iterations must be at least 1, got " + count);
        }
        this.iterations = count;
        return this;
    }

    /**
     * Repeat.
     *
     * @param test
     *            the test
     */
    private void repeat(final Runnable test) {
        for (int i = 0; i < this.iterations; i++) {
            test.run();
        }
    }

    /**
     * Enables {@code clear()} verification.
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkClear() {
        return this.checkClear(true);
    }

    /**
     * Toggles {@code clear()} verification.
     *
     * @param value
     *            {@code true} to enable the check, {@code false} to disable it
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkClear(final boolean value) {
        this.worker.setCheckClear(value ? CheckClear.ON : CheckClear.OFF);
        return this;
    }

    /**
     * Enables public-constructor verification.
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkConstructor() {
        return this.checkConstructor(true);
    }

    /**
     * Toggles public-constructor verification.
     *
     * @param value
     *            {@code true} to enable the check, {@code false} to disable it
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkConstructor(final boolean value) {
        this.worker.setCheckConstructor(value ? CheckConstructor.ON : CheckConstructor.OFF);
        return this;
    }

    /**
     * Enables {@code equals}, {@code hashCode}, {@code toString}, and {@code canEqual} verification.
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkEquals() {
        return this.checkEquals(true);
    }

    /**
     * Toggles {@code equals}, {@code hashCode}, {@code toString}, and {@code canEqual} verification.
     *
     * @param value
     *            {@code true} to enable the check, {@code false} to disable it
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkEquals(final boolean value) {
        this.worker.setCheckEquals(value ? CheckEquals.ON : CheckEquals.OFF);
        return this;
    }

    /**
     * Enables object-method checks and propagates EqualsVerifier assertion failures.
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> strictEqualsVerifier() {
        return this.strictEqualsVerifier(true);
    }

    /**
     * Controls whether EqualsVerifier failures fail the test. Enabling strict mode also enables {@link #checkEquals()}.
     * Disabling it restores warning-only behavior without disabling object-method checks.
     *
     * @param value
     *            whether to propagate EqualsVerifier failures
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> strictEqualsVerifier(final boolean value) {
        this.worker.setStrictEqualsVerifier(value);
        if (value) {
            this.checkEquals();
        }
        return this;
    }

    /**
     * Requires the type under test to be serializable and validates a serialization round-trip.
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkSerializable() {
        return this.checkSerializable(true);
    }

    /**
     * Toggles strict serializable validation.
     *
     * @param value
     *            {@code true} to require serialization support, {@code false} to skip the strict requirement
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> checkSerializable(final boolean value) {
        this.worker.setCheckSerializable(value ? CheckSerialize.ON : CheckSerialize.OFF);
        return this;
    }

    /**
     * Enables recursive sample-data generation for supported property types.
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> loadData() {
        return this.loadData(true);
    }

    /**
     * Toggles recursive sample-data generation for supported property types.
     *
     * @param value
     *            {@code true} to enable generated data, {@code false} to disable it
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> loadData(final boolean value) {
        this.worker.setLoadData(value ? LoadData.ON : LoadData.OFF);
        return this;
    }

    /**
     * Supplies values for an exact declared type, including constructor arguments and nested bean properties.
     *
     * @param <V>
     *            the value type
     * @param type
     *            the declared type, such as {@code int.class}
     * @param supplier
     *            the source of test values
     *
     * @return this builder
     */
    public <V> JavaBeanTesterBuilder<T, E> valueForType(final Class<V> type, final Supplier<? extends V> supplier) {
        this.worker.getTypeSuppliers().put(Objects.requireNonNull(type), Objects.requireNonNull(supplier));
        return this;
    }

    /**
     * Supplies values for a named property of the bean under test, taking precedence over type suppliers.
     *
     * @param name
     *            the JavaBeans property name
     * @param supplier
     *            the source of test values
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> valueForProperty(final String name, final Supplier<?> supplier) {
        this.worker.getPropertySuppliers().put(Objects.requireNonNull(name), Objects.requireNonNull(supplier));
        return this;
    }

    /**
     * Registers a fallback for types that suppliers and built-in generation do not handle. Providers run in
     * registration order until one returns a value assignable to the requested type. Null samples bypass providers.
     *
     * @param provider
     *            receives the declared type and returns a sample or {@link Optional#empty()} to defer
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> valueProvider(final Function<Class<?>, ? extends Optional<?>> provider) {
        this.worker.getValueProviders().add(Objects.requireNonNull(provider, "provider"));
        return this;
    }

    /**
     * Skip the equality comparison after a serialization round trip. Serialization and deserialization must still
     * succeed.
     *
     * @return the java bean tester builder
     */
    public JavaBeanTesterBuilder<T, E> skipStrictSerializable() {
        this.worker.setSkipStrictSerializable(SkipStrictSerialize.ON);
        return this;
    }

    /**
     * Excludes properties from accessor checks, population and copying. Use a dotted path such as
     * {@code address.zipCode} for nested beans. Each segment must name an existing JavaBeans property.
     *
     * @param propertyNames
     *            the bean property names to exclude
     *
     * @return this builder
     */
    public JavaBeanTesterBuilder<T, E> skip(final String... propertyNames) {
        if (propertyNames != null) {
            this.worker.getSkipThese().addAll(Arrays.asList(propertyNames));
        }
        return this;
    }

    /**
     * Runs the configured bean validation flow.
     */
    public void test() {
        this.repeat(this.worker::test);
    }

    /**
     * Verifies that a private constructor can be exercised.
     */
    public void testPrivateConstructor() {
        this.repeat(() -> ConstructorInstance.inaccessible(this.worker.getClazz()));
    }

    /**
     * Runs only the object-method checks for the configured class.
     */
    public void testObjectMethods() {
        this.repeat(this.worker::equalsHashCodeToStringSymmetricTest);
    }

    /**
     * Runs getter/setter checks against the supplied instance.
     *
     * @param instance
     *            the instance to populate and verify
     */
    public void testInstance(final T instance) {
        this.repeat(() -> this.worker.getterSetterTests(instance));
    }

    /**
     * Compares two prepared instances using the configured equality options.
     *
     * @param instance
     *            the instance under test
     * @param expected
     *            the expected comparison instance
     */
    public void testEquals(final T instance, final T expected) {
        this.repeat(() -> this.worker.equalsTests(instance, expected));
    }

}
