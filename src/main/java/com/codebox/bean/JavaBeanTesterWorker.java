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
import com.codebox.enums.LoadType;
import com.codebox.enums.SkipStrictSerialize;
import com.codebox.instance.ClassInstance;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.Externalizable;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import lombok.Data;

import nl.jqno.equalsverifier.EqualsVerifier;
import nl.jqno.equalsverifier.Warning;

import org.junit.jupiter.api.Assertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Class JavaBeanTesterWorker.
 *
 * @param <T>
 *            the generic type
 * @param <E>
 *            the element type
 */
@Data
class JavaBeanTesterWorker<T, E> {

    /** The Constant logger. */
    private static final Logger logger = LoggerFactory.getLogger(JavaBeanTesterWorker.class);

    /** The type suppliers. */
    private final Map<Class<?>, Supplier<?>> typeSuppliers = new HashMap<>();

    /** The property suppliers. */
    private final Map<String, Supplier<?>> propertySuppliers = new HashMap<>();

    /** The check clear. */
    private CheckClear checkClear;

    /** The check constructor. */
    private CheckConstructor checkConstructor;

    /** The check equals. */
    private CheckEquals checkEquals;

    /** Propagate EqualsVerifier failures instead of logging them. */
    private boolean strictEqualsVerifier;

    /** The check serializable. */
    private CheckSerialize checkSerializable;

    /** The load data. */
    private LoadData loadData;

    /** The clazz. */
    private final Class<T> clazz;

    /** The extension. */
    private Class<E> extension;

    /** The skip strict serialize. */
    private SkipStrictSerialize skipStrictSerializable;

    /** The skip these. */
    private Set<String> skipThese = new HashSet<>();

    /** Shared only during one equality comparison. */
    private Map<ValueBuilder.SampleKey, Object> identityValues;

    /** Types on the current path, including the bean under test. */
    private final Set<Class<?>> ancestors = new HashSet<>();

    /**
     * Instantiates a new java bean tester worker.
     *
     * @param newClazz
     *            the clazz
     */
    JavaBeanTesterWorker(final Class<T> newClazz) {
        this.clazz = newClazz;
        this.ancestors.add(newClazz);
    }

    /**
     * Instantiates a new java bean tester worker.
     *
     * @param newClazz
     *            the clazz
     * @param newExtension
     *            the extension
     */
    JavaBeanTesterWorker(final Class<T> newClazz, final Class<E> newExtension) {
        this(newClazz);
        this.extension = newExtension;
    }

    /**
     * Load extension.
     *
     * @param instance
     *            the instance
     */
    private void loadExtension(final E instance) {
        final JavaBeanTesterWorker<E, Object> worker = new JavaBeanTesterWorker<>(this.extension);
        worker.setLoadData(this.loadData);
        worker.typeSuppliers.putAll(this.typeSuppliers);
        if (this.clazz.isAssignableFrom(this.extension)) {
            worker.propertySuppliers.putAll(this.propertySuppliers);
            worker.skipThese.addAll(this.skipThese);
        }
        worker.getterSetterTests(instance);
    }

    /**
     * New instance.
     *
     * @param <L>
     *            the l
     * @param type
     *            the type
     * @return the l
     */
    private <L> L newInstance(final Class<L> type) {
        final ValueBuilder arguments = new ValueBuilder(this.typeSuppliers, this.ancestors, this.identityValues);
        arguments.setLoadData(LoadData.ON);
        return new ClassInstance<L>(arguments).newInstance(type);
    }

    /**
     * Tests the clear, get, set, equals, hashCode, toString, serializable, and constructor(s) methods of the specified
     * class.
     */
    public void test() {

        // Test Getter/Setter
        this.getterSetterTests(this.newInstance(this.clazz));

        // Test Clear
        if (this.checkClear != CheckClear.OFF) {
            this.clearTest();
        }

        // Test constructor
        if (this.checkConstructor != CheckConstructor.OFF) {
            this.constructorsTest();
        }

        // Test Serializable (internally uses on/off/strict checks)
        this.checkSerializableTest();

        // Test Equals
        if (this.checkEquals == CheckEquals.ON) {
            this.equalsHashCodeToStringSymmetricTest();
        }

    }

    /**
     * Getter Setter Tests.
     *
     * @param instance
     *            the instance of class under test.
     */
    void getterSetterTests(final T instance) {
        this.populate(instance, false);
    }

    /**
     * Track changes only for the comparison between a fresh bean and a populated one.
     *
     * @param instance
     *            the instance
     * @param compareDefaults
     *            the compare defaults
     * @return true, if successful
     */
    private boolean populate(final T instance, final boolean compareDefaults) {
        boolean changed = false;
        final PropertyDescriptor[] props = this.getProps(this.clazz);
        for (final PropertyDescriptor prop : props) {
            Method getter = prop.getReadMethod();
            final Method setter = prop.getWriteMethod();

            // Java Metro Bug Patch (Boolean Wrapper usage of 'is' possible
            if (getter == null && setter != null) {
                final String isBooleanWrapper = "is" + setter.getName().substring(3);
                try {
                    getter = this.clazz.getMethod(isBooleanWrapper);
                } catch (NoSuchMethodException | SecurityException e) {
                    // Do nothing
                }
            }

            if (getter != null && setter != null) {
                // We have both a get and set method for this property
                final Class<?> returnType = getter.getReturnType();
                final Class<?>[] params = setter.getParameterTypes();

                if (params.length == 1 && params[0] == returnType) {
                    // The set method has 1 argument, which is of the same type as the return type of the get method, so
                    // we can test this property
                    try {
                        // Build a value of the correct type to be passed to the set method
                        final boolean custom = this.propertySuppliers.containsKey(prop.getName())
                                || this.typeSuppliers.containsKey(returnType);
                        final Object value = this.propertyValue(prop, returnType, LoadType.STANDARD_DATA);

                        // Build an instance of the bean that we are testing (each property test gets a new instance)
                        final T bean = this.newInstance(this.clazz);

                        // Call the set method, then check the same value comes back out of the get method
                        setter.invoke(bean, value);

                        if (compareDefaults && !changed) {
                            changed = !Objects.deepEquals(getter.invoke(instance), value);
                        }
                        setter.invoke(instance, value);

                        final Object expectedValue = value;
                        Object actualValue = getter.invoke(bean);

                        // java.util.Date normalization patch
                        //
                        // Date is zero based so it adds 1 through normalization. Since we always pass '1' here, it is
                        // the same as stating February. Thus we roll over the month quite often into March towards
                        // end of the month resulting in '1' != '2' situation. The reason we pass '1' is that we are
                        // testing the content of the object and have no idea it is a date to start with. It is simply
                        // that it sees getters/setters and tries to load them appropriately. The underlying problem
                        // with that is that the Date object performs normalization to avoid dates like 2-30 that do
                        // not exist and is not a typical getter/setter use-case. It is also deprecated but we don't
                        // want to simply skip all deprecated items as we intend to test as much as possible.
                        //
                        if (this.clazz == Date.class && prop.getName().equals("month")
                                && expectedValue.equals(Integer.valueOf("1"))
                                && actualValue.equals(Integer.valueOf("2"))) {
                            actualValue = Integer.valueOf("1");
                        }

                        Assertions.assertEquals(expectedValue, actualValue,
                                String.format("Failed while testing property '%s' of class '%s'", prop.getName(),
                                        this.clazz.getName()));

                        // Exercise a second write only on the probe, leaving the supplied instance populated as before.
                        if (!returnType.isArray() && !custom) {
                            final Object alternate = ValueBuilder.setAlternateValues(returnType);
                            if (alternate != null) {
                                setter.invoke(bean, alternate);
                                Assertions.assertEquals(alternate, getter.invoke(bean),
                                        () -> "Failed alternate value for property '" + prop.getName() + "' of class '"
                                                + this.clazz.getName() + "'");
                            }
                        }

                    } catch (final IllegalAccessException | IllegalArgumentException | InvocationTargetException
                            | SecurityException e) {
                        Assertions.fail(String.format(
                                "An exception was thrown while testing class '%s' with the property (getter/setter) '%s': '%s'",
                                this.clazz.getName(), prop.getName(), e.toString()));
                    }
                }
            }
        }
        return changed;
    }

    /**
     * Clear test.
     */
    void clearTest() {
        final Method[] methods = this.clazz.getDeclaredMethods();
        for (final Method method : methods) {
            if (method.getName().equals("clear")) {
                final T newClass = this.newInstance(this.clazz);
                final T expectedClass = this.newInstance(this.clazz);
                try {
                    // Perform any Post Construction on object without parameters
                    List<Annotation> annotations = null;
                    for (final Method mt : methods) {
                        annotations = Arrays.asList(mt.getAnnotations());
                        for (final Annotation annotation : annotations) {
                            // XXX On purpose logic change to support both javax and jakarta namespace for annotations
                            if ("PostConstruct".equals(annotation.annotationType().getSimpleName())
                                    && mt.getParameterTypes().length == 0) {
                                // Invoke method newClass
                                mt.invoke(newClass);
                                // Invoke method expectedClass
                                mt.invoke(expectedClass);
                            }
                        }
                    }
                    // Invoke clear only on newClass
                    newClass.getClass().getMethod("clear").invoke(newClass);
                    Assertions.assertEquals(expectedClass, newClass,
                            String.format("Clear method does not match new object '%s'", this.clazz));
                } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException
                        | NoSuchMethodException | SecurityException e) {
                    Assertions.fail(String.format("An exception was thrown while testing the Clear method '%s' : '%s'",
                            this.clazz.getName(), e.toString()));
                }
            }
        }
    }

    /**
     * Constructors test.
     */
    void constructorsTest() {
        for (final Constructor<?> constructor : this.clazz.getConstructors()) {

            // Skip deprecated constructors
            if (constructor.isAnnotationPresent(Deprecated.class)) {
                continue;
            }

            final Class<?>[] types = constructor.getParameterTypes();

            final Object[] values = new Object[constructor.getParameterTypes().length];

            // Load Data
            for (int i = 0; i < values.length; i++) {
                values[i] = this.buildValue(types[i], LoadType.STANDARD_DATA, Set.of());
            }

            try {
                constructor.newInstance(values);
            } catch (final InstantiationException | IllegalAccessException | InvocationTargetException e) {
                Assertions.fail(
                        String.format("An exception was thrown while testing the constructor(s) '%s' with '%s': '%s'",
                                constructor.getName(), Arrays.toString(values), e.toString()));
            }

            // TODO 1/12/2019 JWL Add checking of new object properties
        }
    }

    /**
     * Check Serializable test.
     */
    void checkSerializableTest() {
        final T object = this.newInstance(this.clazz);
        if (this.implementsSerializable(object)) {
            final T newObject = this.canSerialize(object);
            if (this.skipStrictSerializable != SkipStrictSerialize.ON) {
                Assertions.assertEquals(object, newObject);
            }
            return;
        }

        // Only throw error when specifically checking on serialization
        if (this.checkSerializable == CheckSerialize.ON) {
            Assertions.fail(String.format("Class is not serializable '%s'", object.getClass().getName()));
        }
    }

    /**
     * Implements serializable.
     *
     * @param object
     *            the object
     *
     * @return true, if successful
     */
    boolean implementsSerializable(final T object) {
        return object instanceof Externalizable || object instanceof Serializable;
    }

    /**
     * Can serialize.
     *
     * @param object
     *            the object
     *
     * @return object read after serialization
     */
    @SuppressWarnings("unchecked")
    T canSerialize(final T object) {
        byte[] byteArray = null;

        // Serialize data
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(object);
            byteArray = baos.toByteArray();
        } catch (final IOException e) {
            Assertions.fail(String.format("An exception was thrown while serializing the class '%s': '%s',",
                    object.getClass().getName(), e.toString()));
            return null;
        }

        // Deserialize Data
        try (ByteArrayInputStream bais = new ByteArrayInputStream(byteArray);
                ObjectInputStream ois = new ObjectInputStream(bais)) {
            return (T) ois.readObject();
        } catch (final ClassNotFoundException | IOException e) {
            Assertions.fail(String.format("An exception was thrown while deserializing the class '%s': '%s',",
                    object.getClass().getName(), e.toString()));
        }
        return null;
    }

    /**
     * Property value.
     *
     * @param property
     *            the property
     * @param type
     *            the type
     * @param loadType
     *            the load type
     * @return the object
     */
    private Object propertyValue(final PropertyDescriptor property, final Class<?> type, final LoadType loadType) {
        final Supplier<?> supplier = this.propertySuppliers.getOrDefault(property.getName(),
                this.typeSuppliers.get(type));
        if (supplier != null) {
            return ValueBuilder.suppliedValue(supplier, type,
                    "property '" + property.getName() + "' on " + this.clazz.getName());
        }
        return this.buildValue(type, loadType, this.nestedSkips(property.getName()));
    }

    /**
     * Nested skips.
     *
     * @param name
     *            the name
     * @return the set
     */
    private Set<String> nestedSkips(final String name) {
        if (this.skipThese.isEmpty()) {
            return Set.of();
        }
        final String prefix = name + ".";
        final Set<String> nested = new HashSet<>();
        for (final String path : this.skipThese) {
            if (path.startsWith(prefix)) {
                nested.add(path.substring(prefix.length()));
            }
        }
        return Set.copyOf(nested);
    }

    /**
     * Builds the value.
     *
     * @param <R>
     *            the generic type
     * @param returnType
     *            the return type
     * @param loadType
     *            the load type
     * @param skipped
     *            paths relative to this value
     *
     * @return the object
     */
    private <R> Object buildValue(final Class<R> returnType, final LoadType loadType, final Set<String> skipped) {
        final ValueBuilder valueBuilder = new ValueBuilder(this.typeSuppliers, this.ancestors, this.identityValues);
        valueBuilder.setLoadData(this.loadData);
        return valueBuilder.buildValue(returnType, loadType, skipped);
    }

    /**
     * Tests the equals/hashCode/toString methods of the specified class.
     */
    public void equalsHashCodeToStringSymmetricTest() {
        // Run Equals Verifier
        this.processEqualsVerifierSymmetricTest();

        this.identityValues = new HashMap<>();
        try {
            this.compareInstances();
        } finally {
            this.identityValues = null;
        }
    }

    /**
     * Compare instances.
     */
    private void compareInstances() {
        // Create two new instances of the class under test and test equals, hashcode, and toString on them
        final T x = this.newInstance(this.clazz);
        final T y = this.newInstance(this.clazz);
        this.processClassEqualsHashCodeToStringSymmetricTest(x, y);

        // If there is an extension, create an instance and test equals, hashcode, and toString on it against the empty
        // class instance
        if (this.extension != null) {
            final E ext;
            try {
                ext = this.newInstance(this.extension);
            } catch (final AssertionError | RuntimeException | LinkageError e) {
                throw new AssertionError(this.extensionFailureMessage(), e);
            }
            Assertions.assertNotNull(ext, this::extensionFailureMessage);
            this.processExtensionEqualsHashCodeToStringSymmetricTest(y, ext);
        }
    }

    /**
     * Extension failure message.
     *
     * @return the string
     */
    private String extensionFailureMessage() {
        return "Could not instantiate extension " + this.extension.getName() + ". "
                + JavaBeanTester.extensionHint(this.clazz);
    }

    /**
     * Process equals verifier symmetric test.
     */
    private void processEqualsVerifierSymmetricTest() {
        // Run Equals Verifier
        try {
            EqualsVerifier.simple().forClass(this.clazz).suppress(Warning.BIGDECIMAL_EQUALITY).verify();
        } catch (AssertionError e) {
            if (this.strictEqualsVerifier) {
                throw e;
            }
            JavaBeanTesterWorker.logger.warn("EqualsVerifier attempt failed: {}", e.getMessage());
        }
    }

    /**
     * Process class equals hash code to string symmetric test.
     *
     * @param x
     *            the x
     * @param y
     *            the y
     */
    private void processClassEqualsHashCodeToStringSymmetricTest(final T x, final T y) {
        // Verify that the objects were created successfully before testing equals, hashcode, and toString
        Assertions.assertNotNull(x,
                String.format("Create new instance of class '%s' resulted in null", this.clazz.getName()));
        Assertions.assertNotNull(y,
                String.format("Create new instance of class '%s' resulted in null", this.clazz.getName()));

        // Test Equals, HashCode, and ToString on Empty Objects
        Assertions.assertEquals(x, y,
                String.format(".equals() should be consistent for two empty objects of type %s", this.clazz.getName()));
        Assertions.assertEquals(x.hashCode(), y.hashCode(), String
                .format(".hashCode() should be consistent for two empty objects of type %s", this.clazz.getName()));
        Assertions.assertEquals(x.toString(), y.toString(), String
                .format(".toString() should be consistent for two empty objects of type %s", this.clazz.getName()));

        // Test One Sided Tests on Empty Objects
        Assertions.assertNotEquals(x, null,
                String.format("An empty object of type %s should not be equal to null", this.clazz.getName()));
        Assertions.assertEquals(x, x,
                String.format("An empty object of type %s should be equal to itself", this.clazz.getName()));

        // If the class has setters, the previous tests would have been against empty classes
        // If so, load the classes and re-test
        if (this.classHasSetters(this.clazz)) {
            // Populate Side X
            if (this.populate(x, true)) {
                Assertions.assertNotEquals(y, x, String.format(
                        ".equals() should distinguish empty and loaded objects of type %s", this.clazz.getName()));
            } else {
                Assertions.assertEquals(y, x);
            }

            // Populate Side Y
            this.getterSetterTests(y);

            // ReTest Equals and HashCode
            if (this.loadData == LoadData.ON) {
                Assertions.assertEquals(x, y,
                        String.format(".equals() should be equal for two instances of type %s with loaded data",
                                this.clazz.getName()));
                Assertions.assertEquals(x.hashCode(), y.hashCode(),
                        String.format(".hashCode() should be equal for two instances of type %s with loaded data",
                                this.clazz.getName()));
            } else {
                assertEqualityContract(x, y);
            }
        }

        // Create Immutable Instance
        try {
            final T e = this.newInstance(this.clazz);
            ByteBuddyBeanCopier.copy(x, e, (value, targetType) -> {
                if (targetType == boolean.class) {
                    return value == null ? Boolean.FALSE : value;
                }
                return value;
            }, this.skipThese);
            Assertions.assertEquals(e, x);
            Assertions.assertEquals(e.hashCode(), x.hashCode());
        } catch (final Exception e) {
            JavaBeanTesterWorker.logger.trace("Do nothing class is not mutable", e);
        }
    }

    /**
     * Process extension equals hash code to string symmetric test.
     *
     * @param y
     *            the y
     * @param ext
     *            the ext
     */
    private void processExtensionEqualsHashCodeToStringSymmetricTest(final T y, final E ext) {
        // Test Extension Equals and ToString on Empty Objects
        Assertions.assertNotEquals(ext, y,
                String.format(".equals() should not be equal for extension of type %s and empty object of type %s",
                        this.extension.getName(), this.clazz.getName()));
        Assertions.assertNotEquals(ext.toString(), y.toString(),
                String.format(".toString() should not be equal for extension of type %s and empty object of type %s",
                        this.extension.getName(), this.clazz.getName()));

        // Test Extension One Sided Tests on Empty Objects
        Assertions.assertNotEquals(ext, null,
                String.format("An empty extension of type %s should not be equal to null", this.clazz.getName()));
        Assertions.assertEquals(ext, ext,
                String.format("An empty extension of type %s should be equal to itself", this.extension.getName()));

        // If the class has setters, the previous tests would have been against empty classes
        // If so, load the classes and re-test
        if (this.classHasSetters(this.clazz)) {
            // Populate Extension Side Ext
            this.loadExtension(ext);

            // ReTest Extension Equals (flip)
            Assertions.assertNotEquals(y, ext,
                    String.format(".equals() should not be equal for extension of type %s and empty object of type %s",
                            this.extension.getName(), this.clazz.getName()));

            // Populate Side Y
            this.getterSetterTests(y);

            // ReTest Extension Equals and ToString
            Assertions.assertNotEquals(ext, y,
                    String.format(".equals() should not be equal for extension of type %s and empty object of type %s",
                            this.extension.getName(), this.clazz.getName()));
            Assertions.assertNotEquals(ext.toString(), y.toString(),
                    String.format(
                            ".toString() should not be equal for extension of type %s and empty object of type %s",
                            this.extension.getName(), this.clazz.getName()));
        }

        // If class is final, use Object.class for comparison needs
        if (Modifier.isFinal(clazz.getModifiers())) {
            JavaBeanTesterWorker.logger.trace("Final object does not go through final equals check");
            return;
        }

        // Create Extension Immutable Instance
        try {
            final E e = this.newInstance(this.extension);
            ByteBuddyBeanCopier.copy(ext, e, (value, targetType) -> {
                if (targetType == boolean.class) {
                    return value == null ? Boolean.FALSE : value;
                }
                return value;
            }, this.skipThese);
            Assertions.assertEquals(e, ext);
            Assertions.assertEquals(e.hashCode(), ext.hashCode());
        } catch (final Exception e) {
            JavaBeanTesterWorker.logger.trace("Do nothing class is not mutable", e);
        }
    }

    /**
     * Check symmetry and the one-way implication from equality to matching hash codes.
     *
     * @param left
     *            first object
     * @param right
     *            second object
     */
    private static void assertEqualityContract(final Object left, final Object right) {
        if (left.equals(right)) {
            Assertions.assertEquals(right, left);
            Assertions.assertEquals(left.hashCode(), right.hashCode(), "Equal objects must have equal hash codes");
        } else {
            Assertions.assertNotEquals(right, left);
        }
    }

    /** Preserve the original failure if restoring a property also throws. */
    @FunctionalInterface
    private interface PropertyRestore extends AutoCloseable {
        @Override
        void close() throws IllegalAccessException, InvocationTargetException;
    }

    /**
     * Equals Tests will traverse one object changing values until all have been tested against another object. This is
     * done to effectively test all paths through equals.
     *
     * @param instance
     *            the class instance under test.
     * @param expected
     *            the instance expected for tests.
     */
    void equalsTests(final T instance, final T expected) {

        if (this.strictEqualsVerifier) {
            this.processEqualsVerifierSymmetricTest();
        }
        assertEqualityContract(instance, expected);

        final PropertyDescriptor[] props = this.getProps(instance.getClass());
        for (final PropertyDescriptor prop : props) {
            Method getter = prop.getReadMethod();
            final Method setter = prop.getWriteMethod();

            // Java Metro Bug Patch (Boolean Wrapper usage of 'is' possible
            if (getter == null && setter != null) {
                final String isBooleanWrapper = "is" + setter.getName().substring(3);
                try {
                    getter = this.clazz.getMethod(isBooleanWrapper);
                } catch (NoSuchMethodException | SecurityException e) {
                    // Do nothing
                }
            }

            if (getter != null && setter != null) {
                // We have both a get and set method for this property
                final Class<?> returnType = getter.getReturnType();
                final Class<?>[] params = setter.getParameterTypes();

                if (params.length == 1 && params[0] == returnType) {
                    // The set method has 1 argument, which is of the same type as the return type of the get method, so
                    // we can test this property
                    try {
                        // Save original value
                        final Object original = getter.invoke(instance);

                        final Object alternate = this.propertyValue(prop, returnType, LoadType.ALTERNATE_DATA);
                        try (PropertyRestore restore = () -> setter.invoke(instance, original)) {
                            setter.invoke(instance, alternate);
                            assertEqualityContract(instance, expected);
                            setter.invoke(instance, this.propertyValue(prop, returnType, LoadType.NULL_DATA));
                            assertEqualityContract(instance, expected);
                        }

                    } catch (final IllegalAccessException | IllegalArgumentException | InvocationTargetException
                            | SecurityException e) {
                        Assertions.fail(
                                String.format("An exception was thrown while testing the property (equals) '%s': '%s'",
                                        prop.getName(), e.toString()));
                    }
                }
            }
        }
    }

    /**
     * Class has setters.
     *
     * @param clazz
     *            the clazz
     *
     * @return true, if successful
     */
    private boolean classHasSetters(final Class<T> clazz) {
        return Arrays.stream(this.getProps(clazz))
                .anyMatch(propertyDescriptor -> propertyDescriptor.getWriteMethod() != null);
    }

    /**
     * Gets the props.
     *
     * @param clazz
     *            the clazz
     *
     * @return the props
     */
    private PropertyDescriptor[] getProps(final Class<?> clazz) {
        try {
            final PropertyDescriptor[] props = Introspector.getBeanInfo(clazz).getPropertyDescriptors();
            if (!this.propertySuppliers.isEmpty()) {
                final Set<String> unknown = new HashSet<>(this.propertySuppliers.keySet());
                for (final PropertyDescriptor prop : props) {
                    if (prop.getWriteMethod() != null) {
                        unknown.remove(prop.getName());
                    }
                }
                if (!unknown.isEmpty()) {
                    Assertions.fail("Unknown or read-only properties on " + clazz.getName() + ": " + unknown);
                }
            }
            if (this.skipThese.isEmpty()) {
                return props;
            }
            final Set<String> missing = new HashSet<>();
            for (final String path : this.skipThese) {
                if (!hasPath(props, path)) {
                    missing.add(path);
                }
            }
            final List<PropertyDescriptor> usedProps = new ArrayList<>(props.length);
            for (final PropertyDescriptor prop : props) {
                if (!this.skipThese.contains(prop.getName())) {
                    usedProps.add(prop);
                }
            }
            if (!missing.isEmpty()) {
                Assertions.fail(String.format("Cannot skip properties that do not exist on '%s': %s", clazz.getName(),
                        missing));
            }
            return usedProps.toArray(new PropertyDescriptor[0]);
        } catch (final IntrospectionException e) {
            Assertions.fail(String.format("An exception was thrown while testing class '%s': '%s'",
                    this.clazz.getName(), e.toString()));
            return new PropertyDescriptor[0];
        }
    }

    /**
     * Validate the complete path even when nested population is disabled or a supplier overrides the parent.
     *
     * @param properties
     *            the properties
     * @param path
     *            the path
     * @return true, if successful
     * @throws IntrospectionException
     *             the introspection exception
     */
    private static boolean hasPath(PropertyDescriptor[] properties, final String path) throws IntrospectionException {
        if (path == null) {
            return false;
        }
        final String[] parts = path.split("\\.", -1);
        for (int i = 0; i < parts.length; i++) {
            final String name = parts[i];
            final PropertyDescriptor property = Arrays.stream(properties).filter(p -> p.getName().equals(name))
                    .findFirst().orElse(null);
            if (property == null || property.getPropertyType() == null) {
                return false;
            }
            if (i + 1 < parts.length) {
                properties = Introspector.getBeanInfo(property.getPropertyType()).getPropertyDescriptors();
            }
        }
        return true;
    }

}
