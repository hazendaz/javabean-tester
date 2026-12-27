/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import lombok.Data;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Boundary cases for JavaBeans discovery, copying and sample generation. */
class BeanEdgeCasesTest {

    /**
     * Instantiates a new bean edge cases test.
     */
    BeanEdgeCasesTest() {
    }

    /**
     * Copy does not invent values for write only properties.
     */
    @Test
    void copyDoesNotInventValuesForWriteOnlyProperties() {
        final WriteOnly target = new WriteOnly();
        ByteBuddyBeanCopier.copy(new WriteOnly(), target, (value, type) -> false);
        Assertions.assertEquals(0, target.writes);
    }

    /**
     * Indexed only property can be skipped but not traversed.
     */
    @Test
    void indexedOnlyPropertyCanBeSkippedButNotTraversed() {
        final var builder = JavaBeanTester.builder(Indexed.class);
        builder.skip("items").test();
        final AssertionError error = Assertions.assertThrows(AssertionError.class,
                () -> builder.skip("items.name").test());
        Assertions.assertTrue(error.getMessage().contains("items.name"));
    }

    /**
     * Rejects null path.
     */
    @Test
    void rejectsNullPath() {
        final var builder = JavaBeanTester.builder(Indexed.class).skip((String) null);
        final AssertionError error = Assertions.assertThrows(AssertionError.class, builder::test);
        Assertions.assertTrue(error.getMessage().contains("Cannot skip"));
    }

    /**
     * Incompatible is getter cannot make a property readable.
     */
    @Test
    void incompatibleIsGetterCannotMakeAPropertyReadable() {
        final AssertionError error = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(WriteOnly.class).valueForProperty("enabled", () -> true).test());
        Assertions.assertTrue(error.getMessage().contains("enabled"));
    }

    /**
     * Abstract types and empty enums reach providers.
     */
    @Test
    void abstractTypesAndEmptyEnumsReachProviders() {
        final AtomicInteger declined = new AtomicInteger();
        final Request request = new Request();
        JavaBeanTester.builder(Request.class).loadData().valueProvider(type -> {
            if (type == Strategy.class) {
                return Optional.of(new Implementation());
            }
            Assertions.assertEquals(NoOptions.class, type);
            declined.incrementAndGet();
            return Optional.empty();
        }).testInstance(request);
        Assertions.assertInstanceOf(Implementation.class, request.getStrategy());
        Assertions.assertEquals(1, declined.get());
        Assertions.assertNull(request.getOption());
    }

    /**
     * Clear ignores unrelated annotations and parameterized hooks.
     */
    @Test
    void clearIgnoresUnrelatedAnnotationsAndParameterizedHooks() {
        JavaBeanTester.builder(Resettable.class).checkClear().test();
    }

    /**
     * Extension equality rejects null and unrelated types.
     */
    @Test
    void extensionEqualityRejectsNullAndUnrelatedTypes() {
        final Object sample = new Object();
        Assertions.assertFalse(JavaBeanTester.CanEqualInterceptor.canEqual(sample, null));
        Assertions.assertFalse(JavaBeanTester.CanEqualInterceptor.canEqual(sample, "other"));
        Assertions.assertFalse(JavaBeanTester.InstanceOfEqualsInterceptor.equals(null, sample));
    }

    /**
     * Copy treats null as false only for primitive boolean targets.
     */
    @Test
    void copyTreatsNullAsFalseOnlyForPrimitiveBooleanTargets() {
        NullableFlag.writes.set(0);
        JavaBeanTester.builder(NullableFlag.class, null).testObjectMethods();
        Assertions.assertEquals(1, NullableFlag.writes.get());
        ByteBuddyBeanCopier.copy(new NullableFlag(), new NullableFlag(), null);
        Assertions.assertEquals(1, NullableFlag.writes.get());
    }

    /**
     * The Class NullableFlag.
     */
    @Data
    public static final class NullableFlag {
        /** The writes. */
        private static final AtomicInteger writes = new AtomicInteger();

        /**
         * Instantiates a new nullable flag.
         */
        public NullableFlag() {
        }

        /**
         * Gets the ready.
         *
         * @return true, if successful
         */
        public Boolean getReady() {
            return null;
        }

        /**
         * Sets the ready.
         *
         * @param ready
         *            the ready
         */
        public void setReady(final boolean ready) {
            Assertions.assertFalse(ready);
            writes.incrementAndGet();
        }
    }

    /**
     * The Class WriteOnly.
     */
    public static final class WriteOnly {
        /** The writes. */
        private int writes;

        /**
         * Instantiates a new write only.
         */
        public WriteOnly() {
        }

        /**
         * Sets the name.
         *
         * @param name
         *            the name
         */
        public void setName(final String name) {
            this.writes++;
        }

        /**
         * Sets the active.
         *
         * @param active
         *            the active
         */
        public void setActive(final boolean active) {
            this.writes++;
        }

        /**
         * Sets the enabled.
         *
         * @param enabled
         *            the enabled
         */
        public void setEnabled(final Boolean enabled) {
            this.writes++;
        }

        /**
         * Checks if is enabled.
         *
         * @return the enabled
         */
        public String isEnabled() {
            return "invalid";
        }
    }

    /**
     * The Class Indexed.
     */
    public static final class Indexed {
        /**
         * Instantiates a new indexed.
         */
        public Indexed() {
        }

        /**
         * Get items.
         *
         * @param index
         *            the index
         *
         * @return the string
         */
        public String getItems(final int index) {
            return "item";
        }

        /**
         * Set items.
         *
         * @param index
         *            the index
         * @param item
         *            the item
         */
        public void setItems(final int index, final String item) {
            Assertions.fail("Indexed setter should not run");
        }
    }

    /**
     * The Class Strategy.
     */
    public abstract static class Strategy {
        /**
         * Instantiates a new strategy.
         */
        public Strategy() {
        }
    }

    /**
     * The Class Implementation.
     */
    public static final class Implementation extends Strategy {

        /**
         * Instantiates a new implementation.
         */
        public Implementation() {
        }
    }

    /**
     * The Enum NoOptions.
     */
    public enum NoOptions {
    }

    /**
     * The Class Request.
     */
    @Data
    public static final class Request {
        /** The strategy. */
        private Strategy strategy;
        /** The option. */
        private NoOptions option;

        /**
         * Instantiates a new request.
         */
        public Request() {
        }
    }

    /**
     * The Class Resettable.
     */
    @Data
    public static final class Resettable {
        /** The state. */
        private int state;

        /**
         * Instantiates a new resettable.
         */
        public Resettable() {
        }

        /**
         * Unrelated.
         */
        @PreDestroy
        public void unrelated() {
            Assertions.fail("Unrelated annotation");
        }

        /**
         * Init.
         *
         * @param ignored
         *            the ignored
         */
        @PostConstruct
        public void init(final int ignored) {
            Assertions.fail("Requires an argument");
        }

        /**
         * Init.
         */
        @PostConstruct
        public void init() {
            this.state = 42;
        }

        /**
         * Clear.
         */
        public void clear() {
            this.state = 42;
        }
    }
}
