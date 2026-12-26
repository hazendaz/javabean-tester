/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Set;

import lombok.Data;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class ByteBuddyBeanCopierTest.
 */
class ByteBuddyBeanCopierTest {

    /**
     * The Class SourceBean.
     */
    @Data
    static class SourceBean {
        /** The name. */
        private String name;

        /** The age. */
        private int age;

        /** The active. */
        private boolean active;

        /** The enabled. */
        private Boolean enabled;

        /**
         * Instantiates a new source bean.
         */
        SourceBean() {
        }
    }

    /**
     * The Class TargetBean.
     */
    @Data
    static class TargetBean {
        /** The name. */
        private String name;

        /** The age. */
        private int age;

        /** The active. */
        private boolean active;

        /** The enabled. */
        private Boolean enabled;

        /**
         * Instantiates a new target bean.
         */
        TargetBean() {
        }
    }

    /**
     * Instantiates a new byte buddy bean copier test.
     */
    ByteBuddyBeanCopierTest() {
    }

    /**
     * Test copy null source or target.
     */
    @Test
    void testCopyNullSourceOrTarget() {
        var target = new TargetBean();
        Assertions.assertDoesNotThrow(() -> ByteBuddyBeanCopier.copy(null, target, null));
        Assertions.assertDoesNotThrow(() -> ByteBuddyBeanCopier.copy(new SourceBean(), null, null));
    }

    /**
     * Test copy properties and converter.
     */
    @Test
    void testCopyPropertiesAndConverter() {
        var source = new SourceBean();
        source.setName("name");
        source.setAge(42);
        source.setActive(true);
        source.setEnabled(Boolean.TRUE);

        var target = new SourceBean();

        ByteBuddyBeanCopier.copy(source, target, (value, targetType) -> Boolean.FALSE);

        Assertions.assertEquals("name", target.getName());
        Assertions.assertEquals(42, target.getAge());
        Assertions.assertFalse(target.isActive());
        Assertions.assertFalse(target.getEnabled());
    }

    /**
     * Test copy skips primitive boolean when no getter.
     */
    @Test
    void testCopySkipsPrimitiveBooleanWhenNoGetter() {
        var source = new PrimitiveSetterOnlySource();
        source.setActive(false);

        var target = new PrimitiveSetterOnlySource();
        target.setActive(true);

        ByteBuddyBeanCopier.copy(source, target, null);

        Assertions.assertTrue(target.active());
    }

    /**
     * Test copy skips primitive boolean when fallback is method is not boolean.
     */
    @Test
    void testCopySkipsPrimitiveBooleanWhenFallbackIsMethodIsNotBoolean() {
        var source = new NonBooleanIsMethodSource();
        source.setActive(false);

        var target = new NonBooleanIsMethodSource();
        target.setActive(true);

        ByteBuddyBeanCopier.copy(source, target, null);

        Assertions.assertTrue(target.active());
    }

    /**
     * Test copy wraps getter invocation failures.
     */
    @Test
    void testCopyWrapsGetterInvocationFailures() {
        var source = new FailingGetterSource();
        var target = new FailingGetterSource();

        RuntimeException exception = Assertions.assertThrows(RuntimeException.class,
                () -> ByteBuddyBeanCopier.copy(source, target, null));
        Assertions.assertTrue(exception.getMessage().startsWith("Failed to copy property"));
    }

    /**
     * Test copy uses boolean is fallback getter.
     */
    @Test
    void testCopyUsesBooleanIsFallbackGetter() {
        var source = new BooleanIsFallbackSource();
        source.setActive(Boolean.TRUE);

        var target = new BooleanIsFallbackSource();
        ByteBuddyBeanCopier.copy(source, target, null);

        Assertions.assertTrue(target.isActive());
    }

    /**
     * Test utility constructor throws assertion error.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testUtilityConstructorThrowsAssertionError() throws Exception {
        Constructor<ByteBuddyBeanCopier> constructor = ByteBuddyBeanCopier.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        InvocationTargetException exception = Assertions.assertThrows(InvocationTargetException.class,
                constructor::newInstance);
        Assertions.assertInstanceOf(AssertionError.class, exception.getCause());
    }

    /**
     * Test extract property name rejects non getter method.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testExtractPropertyNameRejectsNonGetterMethod() throws Exception {
        Method extract = ByteBuddyBeanCopier.class.getDeclaredMethod("extractPropertyName", Method.class);
        extract.setAccessible(true);

        Method nonGetter = NonGetterMethodBean.class.getMethod("name");
        InvocationTargetException exception = Assertions.assertThrows(InvocationTargetException.class,
                () -> extract.invoke(null, nonGetter));
        Assertions.assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    /**
     * Test copy uses boolean fallback with mismatched setter property name.
     */
    @Test
    void testCopyUsesBooleanFallbackWithMismatchedSetterPropertyName() {
        var source = new BooleanFallbackMismatchBean();
        source.setuRL(true);

        var target = new BooleanFallbackMismatchBean();
        ByteBuddyBeanCopier.copy(source, target, null);

        Assertions.assertTrue(target.isURL());
    }

    /**
     * Boolean fallback honors both accessor names when skipping.
     */
    @Test
    void booleanFallbackHonorsBothAccessorNamesWhenSkipping() {
        final var source = new BooleanFallbackMismatchBean();
        source.setuRL(true);
        final var target = new BooleanFallbackMismatchBean();
        ByteBuddyBeanCopier.copy(source, target, null, Set.of("URL"));
        Assertions.assertFalse(target.isURL());
        ByteBuddyBeanCopier.copy(source, target, null, Set.of("uRL"));
        Assertions.assertFalse(target.isURL());
    }

    /**
     * The Class PrimitiveSetterOnlySource.
     */
    static class PrimitiveSetterOnlySource {
        /** The active. */
        private boolean active;

        /**
         * Instantiates a new primitive setter only source.
         */
        PrimitiveSetterOnlySource() {
        }

        /**
         * Sets the active.
         *
         * @param active
         *            the active
         */
        public void setActive(boolean active) {
            this.active = active;
        }

        /**
         * Active.
         *
         * @return true, if successful
         */
        public boolean active() {
            return this.active;
        }
    }

    /**
     * The Class NonBooleanIsMethodSource.
     */
    static class NonBooleanIsMethodSource {
        /** The active. */
        private boolean active;

        /**
         * Instantiates a new non boolean is method source.
         */
        NonBooleanIsMethodSource() {
        }

        /**
         * Sets the active.
         *
         * @param active
         *            the active
         */
        public void setActive(boolean active) {
            this.active = active;
        }

        /**
         * Active.
         *
         * @return true, if successful
         */
        public boolean active() {
            return this.active;
        }

        /**
         * Checks if is active.
         *
         * @return the active
         */
        public String isActive() {
            return "not-boolean";
        }
    }

    /**
     * The Class BooleanIsFallbackSource.
     */
    static class BooleanIsFallbackSource {
        /** The active. */
        private Boolean active;

        /**
         * Instantiates a new boolean is fallback source.
         */
        BooleanIsFallbackSource() {
        }

        /**
         * Sets the active.
         *
         * @param active
         *            the active
         */
        public void setActive(Boolean active) {
            this.active = active;
        }

        /**
         * Checks if is active.
         *
         * @return true, if successful
         */
        public boolean isActive() {
            return Boolean.TRUE.equals(this.active);
        }
    }

    /**
     * The Class NonGetterMethodBean.
     */
    static class NonGetterMethodBean {
        /**
         * Instantiates a new non getter method bean.
         */
        NonGetterMethodBean() {
        }

        /**
         * Name.
         *
         * @return the string
         */
        public String name() {
            return "value";
        }
    }

    /**
     * The Class BooleanFallbackMismatchBean.
     */
    static class BooleanFallbackMismatchBean {
        /** The url. */
        private boolean url;

        /**
         * Instantiates a new boolean fallback mismatch bean.
         */
        BooleanFallbackMismatchBean() {
        }

        /**
         * Setu rl.
         *
         * @param url
         *            the url
         */
        @SuppressWarnings("java:S100")
        public void setuRL(final boolean url) { // Intentional mixed-case setter to exercise fallback property mapping
            this.url = url;
        }

        /**
         * Checks if is u rl.
         *
         * @return true, if successful
         */
        public boolean isURL() {
            return this.url;
        }
    }

    /**
     * Test copy with acronym (double-uppercase) getter covers the decapitalize "all-caps" branch (L157-158).
     */
    @Test
    void testCopyWithAcronymGetter() {
        var source = new AcronymBean();
        source.setURL("https://example.com");

        var target = new AcronymBean();
        ByteBuddyBeanCopier.copy(source, target, null);

        Assertions.assertEquals("https://example.com", target.getURL());
    }

    /**
     * Methods with an accessor prefix alone do not define a property.
     */
    @Test
    void testCopyWithEmptyPropertyName() {
        var source = new EmptyPropertyNameBean();
        var target = new EmptyPropertyNameBean();
        ByteBuddyBeanCopier.copy(source, target, (value, type) -> Boolean.TRUE);
        Assertions.assertFalse(target.val);
    }

    /**
     * A void-returning method cannot supply a property value.
     */
    @Test
    void testCopyWithVoidReturningGetterMethod() {
        var source = new VoidGetterBean();
        var target = new VoidGetterBean();
        target.setName("keep");
        ByteBuddyBeanCopier.copy(source, target, null);
        Assertions.assertEquals("keep", target.name);
    }

    /**
     * Test copy with single-char property name exercises the decapitalize length-1 branch (L157 false branch when
     * name.length() == 1) and the getXxx/setXxx method named "get" exactly exercises the length > 3 false branch of
     * isGetter (L101).
     */
    @Test
    void testCopyWithSingleCharAndExactGetProperty() {
        var source = new SingleCharPropertyBean();
        source.setX("hello");

        var target = new SingleCharPropertyBean();
        ByteBuddyBeanCopier.copy(source, target, null);

        Assertions.assertEquals("hello", target.getX());
    }

    /**
     * Test copy with a fluent (non-void returning) setter exercises the isSetter false branch for non-void return type
     * (L113 and L114 non-void branch).
     */
    @Test
    void testCopyWithFluentSetter() {
        var source = new FluentSetterBean();
        source.setName("test");

        var target = new FluentSetterBean();
        ByteBuddyBeanCopier.copy(source, target, null);

        // Fluent setter is NOT recognised by isSetter() → name is not copied
        Assertions.assertNull(target.getName());
    }

    /**
     * The Class AcronymBean.
     */
    static class AcronymBean {
        /** The url. */
        private String url;

        /**
         * Instantiates a new acronym bean.
         */
        AcronymBean() {
        }

        /**
         * Gets the URL.
         *
         * @return the URL
         */
        public String getURL() {
            return this.url;
        }

        /**
         * Sets the URL.
         *
         * @param url
         *            the URL
         */
        public void setURL(final String url) {
            this.url = url;
        }
    }

    /** Bean whose only setter is named "set" producing an empty property name. */
    static class EmptyPropertyNameBean {
        /** The val. */
        @SuppressWarnings({ "unused", "java:S100" })
        private boolean val;

        /**
         * Instantiates a new empty property name bean.
         */
        EmptyPropertyNameBean() {
        }

        /**
         * Is.
         *
         * @return true, if successful
         */
        public boolean is() {
            return true;
        }

        /**
         * Set value.
         */
        public void setValue() {
            Assertions.fail("Missing setter argument");
        }

        /**
         * Sets the (empty-property-name setter).
         *
         * @param val
         *            the val
         */
        @SuppressWarnings("java:S100")
        public void set(final boolean val) { // NOSONAR intentional empty-name property for edge-case test
            this.val = val;
        }
    }

    /** Bean with a void "getter" – not recognised by isGetter, exercises L101 branch and L65 false branch. */
    static class VoidGetterBean {
        /** The name. */
        private String name;

        /**
         * Instantiates a new void getter bean.
         */
        VoidGetterBean() {
        }

        /**
         * Gets the name (void – not a valid getter).
         */
        @SuppressWarnings("java:S4144")
        public void getName() { // NOSONAR intentional void "getter" for branch-coverage test
            // void return — not recognised as a getter by ByteBuddyBeanCopier.isGetter()
        }

        /**
         * Sets the name.
         *
         * @param name
         *            the name
         */
        public void setName(final String name) {
            this.name = name;
        }
    }

    /**
     * Bean with a single-char property 'x' and an extra 'get()' method (length 3, not > 3) to exercise the isGetter
     * length-check false branch (L101 A+B+C=F path).
     */
    static class SingleCharPropertyBean {
        /** The x. */
        private String x;

        /**
         * Instantiates a new single char property bean.
         */
        SingleCharPropertyBean() {
        }

        /**
         * Gets the x.
         *
         * @return the x
         */
        public String getX() {
            return this.x;
        }

        /**
         * Sets the x.
         *
         * @param x
         *            the x
         */
        public void setX(final String x) {
            this.x = x;
        }

        /**
         * A method named "get" exactly (length 3, not > 3) – exercises the isGetter length > 3 false branch (L101).
         *
         * @return null
         */
        @SuppressWarnings("java:S100")
        public String get() { // NOSONAR intentional method named "get" for branch-coverage of isGetter
            return null;
        }
    }

    /** Bean with a fluent (non-void) setter – exercises the isSetter non-void-return false branch (L113-114). */
    static class FluentSetterBean {
        /** The name. */
        private String name;

        /**
         * Instantiates a new fluent setter bean.
         */
        FluentSetterBean() {
        }

        /**
         * Gets the name.
         *
         * @return the name
         */
        public String getName() {
            return this.name;
        }

        /**
         * Sets the name (fluent – returns {@code this}; NOT recognised as a setter by isSetter).
         *
         * @param name
         *            the name
         *
         * @return this
         */
        public FluentSetterBean setName(final String name) {
            this.name = name;
            return this;
        }
    }

    /**
     * The Class FailingGetterSource.
     */
    static class FailingGetterSource {
        /**
         * Instantiates a new failing getter source.
         */
        FailingGetterSource() {
        }

        /**
         * Sets the name.
         *
         * @param name
         *            the name
         */
        public void setName(String name) {
        }

        /**
         * Gets the name.
         *
         * @return the name
         */
        public String getName() {
            throw new IllegalStateException("boom");
        }
    }

}
