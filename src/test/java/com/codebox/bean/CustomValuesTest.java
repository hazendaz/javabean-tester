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
        final Outer outer = new Outer();
        JavaBeanTester.builder(Outer.class).loadData().valueForProperty("name", () -> "outer")
                .valueForType(String.class, () -> "valid").testInstance(outer);
        Assertions.assertEquals("outer", outer.getName());
        Assertions.assertEquals("valid", outer.getNested().getName());
    }

    /**
     * Detects getter that always returns true.
     */
    @Test
    void detectsGetterThatAlwaysReturnsTrue() {
        final AssertionError error = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(BrokenFlag.class).test());
        Assertions.assertTrue(error.getMessage().contains("active"));
    }

    /**
     * Detects setter that ignores subsequent writes.
     */
    @Test
    void detectsSetterThatIgnoresSubsequentWrites() {
        final AssertionError error = Assertions.assertThrows(AssertionError.class,
                () -> JavaBeanTester.builder(WriteOnce.class).test());
        Assertions.assertTrue(error.getMessage().contains("count"));
    }

    /**
     * Limits cycles without skipping sibling branches.
     */
    @Test
    void limitsCyclesWithoutSkippingSiblingBranches() {
        final Branch root = new Branch();
        JavaBeanTester.builder(Branch.class).loadData().testInstance(root);
        Assertions.assertNotSame(root.getLeft(), root.getRight());
        Assertions.assertEquals("TEST_VALUE", root.getLeft().getLabel());
        Assertions.assertEquals("TEST_VALUE", root.getRight().getLabel());
        Assertions.assertNull(root.getLeft().getParent().getLeft());
        Assertions.assertNull(root.getLeft().getNext().getNext());
    }

    /**
     * Leaves nested beans unpopulated by default.
     */
    @Test
    void leavesNestedBeansUnpopulatedByDefault() {
        final Branch root = new Branch();
        JavaBeanTester.builder(Branch.class).testInstance(root);
        Assertions.assertNull(root.getLeft().getLabel());
    }

    /**
     * The Class BrokenFlag.
     */
    public static final class BrokenFlag {
        /**
         * Instantiates a new broken flag.
         */
        public BrokenFlag() {
        }

        /**
         * Checks if is active.
         *
         * @return true, if successful
         */
        public boolean isActive() {
            return true;
        }

        /**
         * Sets the active.
         *
         * @param active
         *            the active
         */
        public void setActive(final boolean active) {
            // Deliberately ignored.
        }
    }

    /**
     * The Class WriteOnce.
     */
    public static final class WriteOnce {
        /** The count. */
        private Integer count;

        /**
         * Instantiates a new write once.
         */
        public WriteOnce() {
        }

        /**
         * Gets the count.
         *
         * @return the count
         */
        public Integer getCount() {
            return this.count;
        }

        /**
         * Sets the count.
         *
         * @param count
         *            the count
         */
        public void setCount(final Integer count) {
            if (this.count == null) {
                this.count = count;
            }
        }
    }

    /**
     * The Class Branch.
     */
    @Data
    public static final class Branch {
        /** The left. */
        private Leaf left;
        /** The right. */
        private Leaf right;

        /**
         * Instantiates a new branch.
         */
        public Branch() {
        }
    }

    /**
     * The Class Leaf.
     */
    @Data
    public static final class Leaf {
        /** The label. */
        private String label;
        /** The parent. */
        private Branch parent;
        /** The next. */
        private Leaf next;

        /**
         * Instantiates a new leaf.
         */
        public Leaf() {
        }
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
