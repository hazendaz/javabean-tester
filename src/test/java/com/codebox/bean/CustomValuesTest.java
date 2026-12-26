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

/** Tests for builder-scoped sample data. */
class CustomValuesTest {

    /**
     * Instantiates a new custom values test.
     */
    CustomValuesTest() {
    }

    /**
     * Property overrides type regardless of registration order.
     */
    @Test
    void propertyOverridesTypeRegardlessOfRegistrationOrder() {
        final Person person = new Person();
        final AtomicInteger calls = new AtomicInteger();
        JavaBeanTester.builder(Person.class).valueForProperty("name", () -> "Jeremy")
                .valueForType(String.class, () -> "city-" + calls.incrementAndGet()).testInstance(person);

        Assertions.assertEquals("Jeremy", person.getName());
        Assertions.assertEquals("city-1", person.getCity());
        Assertions.assertEquals(1, calls.get());
        Assertions.assertEquals(1, person.getAge());

        final Person other = new Person();
        JavaBeanTester.builder(Person.class).testInstance(other);
        Assertions.assertEquals("TEST_VALUE", other.getName());
        Assertions.assertEquals("TEST_VALUE", other.getCity());
    }

    /**
     * Supplies primitive values and allows explicit null.
     */
    @Test
    void suppliesPrimitiveValuesAndAllowsExplicitNull() {
        final Person person = new Person();
        person.setName("before");
        JavaBeanTester.builder(Person.class).valueForType(int.class, () -> 42).valueForProperty("name", () -> null)
                .testInstance(person);
        Assertions.assertEquals(42, person.getAge());
        Assertions.assertNull(person.getName());
    }

    /**
     * Skips supplier for excluded property.
     */
    @Test
    void skipsSupplierForExcludedProperty() {
        JavaBeanTester.builder(Person.class).skip("city")
                .valueForProperty("city", () -> Assertions.fail("Skipped supplier ran")).test();
    }

    /**
     * Reports misspelled property.
     */
    @Test
    void reportsMisspelledProperty() {
        final AssertionError error = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(Person.class).valueForProperty("ctiy", () -> "Boston").test());
        Assertions.assertTrue(error.getMessage().contains("ctiy"));
    }

    /**
     * Uses type supplier for instance creation and constructor checks.
     */
    @Test
    void usesTypeSupplierForInstanceCreationAndConstructorChecks() {
        JavaBeanTester.builder(Validated.class).valueForType(String.class, () -> "valid").checkConstructor().test();
    }

    /**
     * Applies type but not outer property supplier to nested beans.
     */
    @Test
    void appliesTypeButNotOuterPropertySupplierToNestedBeans() {
        JavaBeanTester.builder(Outer.class).loadData().valueForProperty("name", () -> "outer")
                .valueForType(String.class, () -> "valid").test();
    }

    /**
     * Uses suppliers during equality checks.
     */
    @Test
    void usesSuppliersDuringEqualityChecks() {
        JavaBeanTester.builder(Nested.class).valueForProperty("name", () -> "valid").checkEquals().loadData().test();
        final Nested instance = new Nested();
        instance.setName("valid");
        final Nested expected = new Nested();
        expected.setName("valid");
        JavaBeanTester.builder(Nested.class).valueForProperty("name", () -> "valid").testEquals(instance, expected);
    }

    /**
     * The Class Person.
     */
    @Data
    public static final class Person {
        /** The name. */
        private String name;
        /** The city. */
        private String city;
        /** The age. */
        private int age;

        /**
         * Instantiates a new person.
         */
        public Person() {
        }
    }

    /**
     * The Class Validated.
     */
    public static final class Validated {
        /**
         * Instantiates a new validated.
         *
         * @param value
         *            the value
         */
        public Validated(final String value) {
            Assertions.assertEquals("valid", value);
        }
    }

    /**
     * The Class Outer.
     */
    @Data
    public static final class Outer {
        /** The name. */
        private String name;
        /** The nested. */
        private Nested nested;

        /**
         * Instantiates a new outer.
         */
        public Outer() {
        }
    }

    /**
     * The Class Nested.
     */
    @Data
    public static final class Nested {
        /** The name. */
        private String name;

        /**
         * Instantiates a new nested.
         */
        public Nested() {
        }

        /**
         * Sets the name.
         *
         * @param name
         *            the name
         */
        public void setName(final String name) {
            Assertions.assertEquals("valid", name);
            this.name = name;
        }
    }
}
