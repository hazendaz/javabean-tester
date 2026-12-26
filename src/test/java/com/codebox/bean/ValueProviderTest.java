/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import lombok.Data;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Fallback generation and property validation. */
class ValueProviderTest {

    /**
     * Instantiates a new value provider test.
     */
    ValueProviderTest() {
    }

    /**
     * Tries providers in order until one supplies an assignable value.
     */
    @Test
    void triesProvidersInOrderUntilOneSuppliesAnAssignableValue() {
        final List<Class<?>> requests = new ArrayList<>();
        final Entry entry = new Entry();
        JavaBeanTester.builder(Entry.class).valueProvider(type -> {
            requests.add(type);
            return Optional.empty();
        }).valueProvider(ValueProviderTest::provideCode)
                .valueProvider(type -> Assertions.fail("Should stop after a match")).testInstance(entry);
        Assertions.assertEquals(List.of(Code.class), requests);
        Assertions.assertEquals(new Id(42), entry.getCode());
        Assertions.assertEquals("TEST_VALUE", entry.getName());
    }

    /**
     * Provide code.
     *
     * @param type
     *            the type
     *
     * @return the optional
     */
    private static Optional<Id> provideCode(final Class<?> type) {
        return Code.class.isAssignableFrom(type) ? Optional.of(new Id(42)) : Optional.empty();
    }

    /**
     * Suppliers built ins and skipped properties bypass providers.
     */
    @Test
    void suppliersBuiltInsAndSkippedPropertiesBypassProviders() {
        final Entry entry = new Entry();
        final var builder = JavaBeanTester.builder(Entry.class)
                .valueProvider(type -> Assertions.fail("Unexpected request for " + type));
        builder.skip("code").testInstance(entry);
        Assertions.assertEquals("TEST_VALUE", entry.getName());
        JavaBeanTester.builder(Entry.class).valueProvider(type -> Assertions.fail("Exact supplier should win"))
                .valueForType(Code.class, () -> new Id(1)).testInstance(entry);
        Assertions.assertEquals(new Id(1), entry.getCode());
        JavaBeanTester.builder(Entry.class).valueProvider(type -> Assertions.fail("Property supplier should win"))
                .valueForProperty("code", () -> new Id(2)).testInstance(entry);
        Assertions.assertEquals(new Id(2), entry.getCode());
    }

    /**
     * Providers are local and may decline.
     */
    @Test
    void providersAreLocalAndMayDecline() {
        final Entry entry = new Entry();
        JavaBeanTester.builder(Entry.class).valueProvider(ValueProviderTest::provideCode).testInstance(entry);
        Assertions.assertNotNull(entry.getCode());
        JavaBeanTester.builder(Entry.class).valueProvider(type -> Optional.empty()).testInstance(entry);
        Assertions.assertNull(entry.getCode());
    }

    /**
     * Rejects incompatible or null provider results.
     */
    @Test
    void rejectsIncompatibleOrNullProviderResults() {
        final AssertionError mismatch = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(Entry.class).valueProvider(type -> Optional.of("bad")).test());
        Assertions.assertTrue(mismatch.getMessage().contains(Code.class.getName()));
        Assertions.assertTrue(mismatch.getMessage().contains(String.class.getName()));
        final AssertionError invalid = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(Entry.class).valueProvider(type -> null).test());
        Assertions.assertTrue(invalid.getMessage().contains("Optional.empty()"));
    }

    /**
     * Supplies constructor arguments.
     */
    @Test
    void suppliesConstructorArguments() {
        JavaBeanTester.builder(Required.class).valueProvider(ValueProviderTest::provideCode).checkConstructor().test();
    }

    /**
     * Nested equality samples include null and restore the original.
     */
    @Test
    void nestedEqualitySamplesIncludeNullAndRestoreTheOriginal() {
        final Container container = new Container();
        final Entry original = container.entry;
        final AtomicInteger calls = new AtomicInteger();
        JavaBeanTester.builder(Container.class).loadData().valueProvider(type -> {
            calls.incrementAndGet();
            return provideCode(type);
        }).testEquals(container, new Container());
        Assertions.assertEquals(1, calls.get());
        Assertions.assertEquals(3, container.writes.size());
        Assertions.assertEquals(new Id(42), container.writes.get(0).getCode());
        Assertions.assertNull(container.writes.get(1));
        Assertions.assertSame(original, container.writes.get(2));
    }

    /**
     * Explicit supplier still overrides the nested null sample.
     */
    @Test
    void explicitSupplierStillOverridesTheNestedNullSample() {
        final Container container = new Container();
        final Entry sample = new Entry();
        JavaBeanTester.builder(Container.class).loadData().valueForType(Entry.class, () -> sample).testEquals(container,
                new Container());
        Assertions.assertSame(sample, container.writes.get(0));
        Assertions.assertSame(sample, container.writes.get(1));
    }

    /**
     * Rejects suppliers for write only properties before calling them.
     */
    @Test
    void rejectsSuppliersForWriteOnlyPropertiesBeforeCallingThem() {
        final AtomicInteger calls = new AtomicInteger();
        final var builder = JavaBeanTester.builder(Accessors.class).valueForProperty("secret",
                () -> calls.incrementAndGet());
        final AssertionError error = Assertions.assertThrows(AssertionError.class, builder::test);
        Assertions.assertTrue(error.getMessage().contains("secret"));
        Assertions.assertTrue(error.getMessage().contains("write-only"));
        Assertions.assertThrows(AssertionError.class, () -> builder.testEquals(new Accessors(), new Accessors()));
        Assertions.assertEquals(0, calls.get());
    }

    /**
     * Accepts boxed boolean is getter and ignores unconfigured write only property.
     */
    @Test
    void acceptsBoxedBooleanIsGetterAndIgnoresUnconfiguredWriteOnlyProperty() {
        final Accessors bean = new Accessors();
        JavaBeanTester.builder(Accessors.class).valueForProperty("active", () -> Boolean.FALSE).testInstance(bean);
        Assertions.assertEquals(Boolean.FALSE, bean.isActive());
    }

    /**
     * The Interface Code.
     */
    public interface Code {
    }

    /**
     * The Record Id.
     *
     * @param number
     *            the number
     */
    public record Id(int number) implements Code {
    }

    /**
     * The Record Required.
     *
     * @param code
     *            the code
     */
    public record Required(Code code) {
        public Required {
            Assertions.assertEquals(new Id(42), code);
        }
    }

    /**
     * The Class Entry.
     */
    @Data
    public static final class Entry {
        /** The code. */
        private Code code;
        /** The name. */
        private String name;

        /**
         * Instantiates a new entry.
         */
        public Entry() {
        }
    }

    /**
     * The Class Container.
     */
    public static final class Container {
        /** The writes. */
        private final List<Entry> writes = new ArrayList<>();
        /** The entry. */
        private Entry entry = new Entry();

        /**
         * Instantiates a new container.
         */
        public Container() {
        }

        /**
         * Gets the entry.
         *
         * @return the entry
         */
        public Entry getEntry() {
            return this.entry;
        }

        /**
         * Sets the entry.
         *
         * @param entry
         *            the entry
         */
        public void setEntry(final Entry entry) {
            this.writes.add(entry);
            this.entry = entry;
        }
    }

    /**
     * The Class Accessors.
     */
    public static final class Accessors {
        /** The active. */
        private Boolean active;

        /**
         * Instantiates a new accessors.
         */
        public Accessors() {
        }

        /**
         * Checks if is active.
         *
         * @return true, if successful
         */
        public Boolean isActive() {
            return this.active;
        }

        /**
         * Sets the active.
         *
         * @param active
         *            the active
         */
        public void setActive(final Boolean active) {
            this.active = active;
        }

        /**
         * Sets the secret.
         *
         * @param secret
         *            the secret
         */
        public void setSecret(final int secret) {
            Assertions.fail("Write-only setter called");
        }
    }
}
