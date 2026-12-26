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

import lombok.Data;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** Interactions between exclusions, population and equality checks. */
class PropertyChecksTest {

    /**
     * Instantiates a new property checks test.
     */
    PropertyChecksTest() {
    }

    /**
     * Skips accessors on bean and generated extension including copies.
     */
    @Test
    void skipsAccessorsOnBeanAndGeneratedExtensionIncludingCopies() {
        Account.accesses.set(0);
        final var builder = JavaBeanTester.builder(Account.class).skip("secret").loadData().checkEquals()
                .valueForProperty("secret", () -> Assertions.fail("Skipped supplier called"));
        builder.test();
        builder.testEquals(new Account(), new Account());
        Assertions.assertEquals(0, Account.accesses.get());
    }

    /**
     * Skips only the requested branch.
     */
    @Test
    void skipsOnlyTheRequestedBranch() {
        final Contacts contacts = new Contacts();
        JavaBeanTester.builder(Contacts.class).loadData().skip("home.city").testInstance(contacts);
        Assertions.assertNull(contacts.getHome().getCity());
        Assertions.assertEquals("TEST_VALUE", contacts.getHome().getStreet());
        Assertions.assertEquals("TEST_VALUE", contacts.getWork().getCity());
    }

    /**
     * Keeps different skip paths separate during equality checks.
     */
    @Test
    void keepsDifferentSkipPathsSeparateDuringEqualityChecks() {
        final AtomicInteger calls = new AtomicInteger();
        JavaBeanTester.builder(Pair.class, null).loadData().skip("first.value")
                .valueForType(String.class, () -> "sample-" + calls.incrementAndGet()).testObjectMethods();
        // The first child skips its only property. The second is generated once and shared across both beans.
        Assertions.assertEquals(1, calls.get());
    }

    /**
     * Validates entire path even without nested generation.
     */
    @Test
    void validatesEntirePathEvenWithoutNestedGeneration() {
        final AssertionError failure = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(Contacts.class).skip("home.ctiy", "work.street").test());
        Assertions.assertTrue(failure.getMessage().contains("home.ctiy"));
        Assertions.assertFalse(failure.getMessage().contains("work.street"));
    }

    /**
     * Accepts samples matching primitive and reference defaults.
     */
    @Test
    void acceptsSamplesMatchingPrimitiveAndReferenceDefaults() {
        JavaBeanTester.builder(Account.class).skip("secret").valueForProperty("active", () -> false).checkEquals()
                .loadData().test();
        JavaBeanTester.builder(Address.class).skip("city").valueForProperty("street", () -> null).checkEquals().test();
    }

    /**
     * Still requires inequality when values change.
     */
    @Test
    void stillRequiresInequalityWhenValuesChange() {
        Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(BadEquality.class, null).checkEquals().test());
    }

    /**
     * Restores original when second supplier value is invalid.
     */
    @Test
    void restoresOriginalWhenSecondSupplierValueIsInvalid() {
        final Account instance = new Account();
        final AtomicInteger calls = new AtomicInteger();
        final AssertionError failure = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(Account.class).skip("secret")
                        .valueForProperty("active", () -> calls.incrementAndGet() == 1 ? Boolean.TRUE : null)
                        .testEquals(instance, new Account()));
        Assertions.assertTrue(failure.getMessage().contains("expected boolean but got null"));
        Assertions.assertFalse(instance.isActive());
    }

    /**
     * Restores original when hash code check fails.
     */
    @Test
    void restoresOriginalWhenHashCodeCheckFails() {
        final BadEquality instance = new BadEquality();
        final AssertionError failure = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(BadEquality.class).testEquals(instance, new BadEquality()));
        Assertions.assertTrue(failure.getMessage().contains("Equal objects"));
        Assertions.assertEquals(0, instance.getNumber());
    }

    /**
     * Restores original when setter mutates before throwing.
     */
    @Test
    void restoresOriginalWhenSetterMutatesBeforeThrowing() {
        final RejectingBean instance = new RejectingBean();
        Assertions.assertThrows(AssertionError.class, () -> JavaBeanTester.builder(RejectingBean.class)
                .valueForProperty("number", () -> -1).testEquals(instance, new RejectingBean()));
        Assertions.assertEquals(7, instance.getNumber());
    }

    /**
     * The Class RejectingBean.
     */
    @Data
    public static final class RejectingBean {
        /** The number. */
        private int number = 7;

        /**
         * Instantiates a new rejecting bean.
         */
        public RejectingBean() {
        }

        /**
         * Sets the number.
         *
         * @param number
         *            the number
         */
        public void setNumber(final int number) {
            this.number = number;
            if (number < 0) {
                throw new IllegalArgumentException("Negative number");
            }
        }
    }

    /**
     * The Class Pair.
     */
    @Data
    public static final class Pair {
        /** The first. */
        private IdentityChild first;
        /** The second. */
        private IdentityChild second;

        /**
         * Instantiates a new pair.
         */
        public Pair() {
        }
    }

    /**
     * The Class IdentityChild.
     */
    public static final class IdentityChild {
        /** The value. */
        private String value;

        /**
         * Instantiates a new identity child.
         */
        public IdentityChild() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return this.value;
        }

        /**
         * Sets the value.
         *
         * @param value
         *            the value
         */
        public void setValue(final String value) {
            this.value = value;
        }
    }

    /**
     * The Class Account.
     */
    @Data
    public static class Account {
        /** The accesses. */
        private static final AtomicInteger accesses = new AtomicInteger();
        /** The active. */
        private boolean active;

        /**
         * Instantiates a new account.
         */
        public Account() {
        }

        /**
         * Gets the secret.
         *
         * @return the secret
         */
        public String getSecret() {
            accesses.incrementAndGet();
            return null;
        }

        /**
         * Sets the secret.
         *
         * @param secret
         *            the secret
         */
        public void setSecret(final String secret) {
            accesses.incrementAndGet();
        }
    }

    /**
     * The Class Contacts.
     */
    @Data
    public static final class Contacts {
        /** The home. */
        private Address home;
        /** The work. */
        private Address work;

        /**
         * Instantiates a new contacts.
         */
        public Contacts() {
        }
    }

    /**
     * The Class Address.
     */
    @Data
    public static final class Address {
        /** The city. */
        private String city;
        /** The street. */
        private String street;

        /**
         * Instantiates a new address.
         */
        public Address() {
        }
    }

    /**
     * The Class BadEquality.
     */
    @Data
    public static final class BadEquality {
        /** The number. */
        private int number;

        /**
         * Instantiates a new bad equality.
         */
        public BadEquality() {
        }

        @Override
        public boolean equals(final Object other) {
            return other instanceof BadEquality;
        }

        @Override
        public int hashCode() {
            return this.number;
        }

        @Override
        public String toString() {
            return Integer.toString(this.number);
        }
    }
}
