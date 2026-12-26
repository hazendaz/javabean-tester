/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class ObjectMethodsTest.
 */
class ObjectMethodsTest {

    /**
     * Instantiates a new object methods test.
     */
    ObjectMethodsTest() {
    }

    /**
     * Object methods.
     */
    @Test
    void objectMethods() {
        JavaBeanTester.builder(SampleBean.class).testObjectMethods();
    }

    /**
     * Strict mode propagates verifier failure without separate check equals.
     */
    @Test
    void strictModePropagatesVerifierFailureWithoutSeparateCheckEquals() {
        final AssertionError failure = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(IdentityEqualsStringBean.class, null).strictEqualsVerifier().test());
        Assertions.assertTrue(failure.getMessage().contains("EqualsVerifier"));
    }

    /**
     * Strict mode applies to direct equality checks.
     */
    @Test
    void strictModeAppliesToDirectEqualityChecks() {
        final var builder = JavaBeanTester.builder(IdentityEqualsStringBean.class, null).strictEqualsVerifier();
        Assertions.assertThrows(AssertionError.class, builder::testObjectMethods);
        Assertions.assertThrows(AssertionError.class,
                () -> builder.testEquals(new IdentityEqualsStringBean(), new IdentityEqualsStringBean()));
        builder.strictEqualsVerifier(false).testObjectMethods();
    }

    /**
     * Strict mode accepts valid equality.
     */
    @Test
    void strictModeAcceptsValidEquality() {
        JavaBeanTester.builder(Value.class, null).strictEqualsVerifier().testObjectMethods();
    }

    /**
     * Permits collisions between unequal beans and generated extensions.
     */
    @Test
    void permitsCollisionsBetweenUnequalBeansAndGeneratedExtensions() {
        final AtomicInteger values = new AtomicInteger();
        JavaBeanTester.builder(CollisionBean.class).valueForType(int.class, values::incrementAndGet)
                .testObjectMethods();
    }

    /**
     * Requires matching hashes for equal prepared objects.
     */
    @Test
    void requiresMatchingHashesForEqualPreparedObjects() {
        final AssertionError failure = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(BrokenHash.class, null).testEquals(new BrokenHash(1), new BrokenHash(2)));
        Assertions.assertTrue(failure.getMessage().contains("Equal objects"));
    }

    /**
     * The Record Value.
     *
     * @param number
     *            the number
     */
    public record Value(int number) {
    }

    /**
     * The Record BrokenHash.
     *
     * @param number
     *            the number
     */
    public record BrokenHash(int number) {
        @Override
        public boolean equals(final Object other) {
            return other instanceof BrokenHash;
        }

        @Override
        public int hashCode() {
            return this.number;
        }
    }

    /**
     * The Class CollisionBean.
     */
    public static class CollisionBean {
        /** The number. */
        private int number;

        /**
         * Instantiates a new collision bean.
         */
        public CollisionBean() {
        }

        /**
         * Gets the number.
         *
         * @return the number
         */
        public int getNumber() {
            return this.number;
        }

        /**
         * Sets the number.
         *
         * @param number
         *            the number
         */
        public void setNumber(final int number) {
            this.number = number;
        }

        @Override
        public boolean equals(final Object other) {
            return other instanceof CollisionBean bean && this.getClass() == bean.getClass()
                    && this.number == bean.number;
        }

        @Override
        public int hashCode() {
            return 0;
        }

        @Override
        public String toString() {
            return "number=" + this.number;
        }
    }

}
