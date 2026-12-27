/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.NotSerializableException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import net.bytebuddy.description.type.TypeDescription;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;
import org.powermock.reflect.Whitebox;

/**
 * The Class JavaBeanTesterTest.
 */
class JavaBeanTesterTest {

    /** The sample bean. */
    private SampleBean sampleBean;

    /** The expected bean. */
    private SampleBean expectedBean;

    /**
     * Instantiates a new java bean tester test.
     */
    JavaBeanTesterTest() {
    }

    /**
     * Inits the.
     */
    @BeforeEach
    void init() {
        this.sampleBean = new SampleBean(null);
        this.expectedBean = new SampleBean(null);
    }

    /**
     * Load full bean with short assertion checks.
     */
    @Test
    void loadFullBean() {
        JavaBeanTester.builder(SampleBean.class).loadData().testInstance(this.sampleBean);
        Assertions.assertNotNull(this.sampleBean.getBooleanWrapper());
        Assertions.assertNotNull(this.sampleBean.getByteWrapper());
        Assertions.assertNotNull(this.sampleBean.getCharacterWrapper());
        Assertions.assertNotNull(this.sampleBean.getDoubleWrapper());
        Assertions.assertNotNull(this.sampleBean.getFloatWrapper());
        Assertions.assertNotNull(this.sampleBean.getIntWrapper());
        Assertions.assertNotNull(this.sampleBean.getLongWrapper());
        Assertions.assertNotNull(this.sampleBean.getShortWrapper());
        Assertions.assertNotNull(this.sampleBean.getByteArray());
    }

    /**
     * Load full bean equals.
     */
    @Test
    void loadFullBeanEquals() {
        JavaBeanTester.builder(SampleBean.class).loadData().testInstance(this.sampleBean);
        JavaBeanTester.builder(SampleBean.class).loadData().testInstance(this.expectedBean);

        this.sampleBean.setSampleDepthBean(new SampleDepthBean());
        this.expectedBean.setSampleDepthBean(new SampleDepthBean());
        this.sampleBean.setEmptyBean(new EmptyBean());
        this.expectedBean.setEmptyBean(new EmptyBean());
        JavaBeanTester.builder(SampleDepthBean.class).loadData().testInstance(this.sampleBean.getSampleDepthBean());
        JavaBeanTester.builder(SampleDepthBean.class).loadData().testInstance(this.expectedBean.getSampleDepthBean());

        JavaBeanTester.builder(SampleBean.class).loadData().testEquals(this.sampleBean, this.expectedBean);
    }

    /**
     * Load full bean equals short.
     */
    @Test
    void loadFullBeanEqualsShort() {
        JavaBeanTester.builder(SampleBean.class).loadData().testInstance(this.sampleBean);
        JavaBeanTester.builder(SampleBean.class).loadData().testInstance(this.expectedBean);
        JavaBeanTester.builder(SampleBean.class).loadData().testEquals(this.sampleBean, this.expectedBean);
    }

    /**
     * Load full bean equals skip underlying.
     */
    @Test
    void loadFullBeanEqualsSkipUnderlying() {
        JavaBeanTester.builder(SampleBean.class).testInstance(this.sampleBean);
        JavaBeanTester.builder(SampleBean.class).testInstance(this.expectedBean);
        JavaBeanTester.builder(SampleBean.class).testEquals(this.sampleBean, this.expectedBean);
    }

    /**
     * Load_full bean skip underlying data.
     */
    @Test
    void loadFullBeanSkipUnderlyingData() {
        JavaBeanTester.builder(SampleBean.class).testInstance(this.sampleBean);
        Assertions.assertNotNull(this.sampleBean.getDoubleWrapper());
    }

    /**
     * Load partial bean equals.
     */
    @Test
    void loadPartialBeanEquals() {
        JavaBeanTester.builder(SampleBean.class).loadData().testInstance(this.sampleBean);
        JavaBeanTester.builder(SampleBean.class).loadData().testInstance(this.expectedBean);

        this.sampleBean.setSampleDepthBean(new SampleDepthBean());
        this.expectedBean.setSampleDepthBean(new SampleDepthBean());
        JavaBeanTester.builder(SampleDepthBean.class).loadData().testInstance(this.sampleBean.getSampleDepthBean());
        JavaBeanTester.builder(SampleDepthBean.class).loadData().testInstance(this.expectedBean.getSampleDepthBean());

        JavaBeanTester.builder(SampleBean.class).loadData().testEquals(this.sampleBean, this.expectedBean);
    }

    /**
     * Load skip bean properties.
     */
    @Test
    void loadSkipBeanProperties() {
        JavaBeanTester.builder(SampleBean.class).loadData().skip("string").testInstance(this.sampleBean);
        Assertions.assertNotNull(this.sampleBean.getDoubleWrapper());
        Assertions.assertNull(this.sampleBean.getString());
    }

    /**
     * Test full bean.
     */
    @Test
    void testFullBean() {
        JavaBeanTester.builder(SampleBean.class).checkEquals().loadData().test();
    }

    /**
     * Test full bean.
     */
    @Test
    void testFullBeanWithExtension() {
        JavaBeanTester.builder(SampleBean.class, SampleExtensionBean.class).checkEquals().loadData().test();
    }

    /**
     * Test full bean null ext.
     */
    @Test
    void testFullBeanNullExt() {
        JavaBeanTester.builder(SampleBean.class).checkEquals().loadData().test();
        JavaBeanTester.builder(SampleValueObject.class).checkEquals().loadData().test();
    }

    /**
     * Test full bean skip underlying data.
     */
    @Test
    void testFullBeanSkipUnderlyingData() {
        JavaBeanTester.builder(SampleBean.class).checkEquals().test();
    }

    /**
     * Test full bean skip underlying data.
     */
    @Test
    void testFullBeanSkipUnderlyingDataWithExtension() {
        JavaBeanTester.builder(SampleBean.class, SampleExtensionBean.class).checkEquals().test();
    }

    /**
     * Test skip bean properties.
     */
    @Test
    void testSkipBeanProperties() {
        JavaBeanTester.builder(SampleBean.class).checkEquals().loadData().skip("string").test();
    }

    /**
     * Test skip unknown bean properties.
     */
    @Test
    void testSkipUnknownBeanProperties() {
        final AssertionFailedError error = Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(SampleBean.class).skip("string", "typo", "removed").test());
        Assertions.assertTrue(error.getMessage().contains(SampleBean.class.getName()));
        Assertions.assertTrue(error.getMessage().contains("typo"));
        Assertions.assertTrue(error.getMessage().contains("removed"));
        Assertions.assertFalse(error.getMessage().contains("string"));
    }

    /**
     * Test skip bean properties.
     */
    @Test
    void testSkipBeanPropertiesWithExtension() {
        JavaBeanTester.builder(SampleBean.class, SampleExtensionBean.class).checkEquals().loadData().skip("string")
                .test();
    }

    /**
     * Test skip bean properties null just ignores the skipping.
     */
    @Test
    void testSkipBeanPropertiesNull() {
        JavaBeanTester.builder(SampleBean.class).checkEquals().loadData().skip((String[]) null).test();
    }

    /**
     * Test skip bean properties null just ignores the skipping.
     */
    @Test
    void testSkipBeanPropertiesNullWithExtension() {
        JavaBeanTester.builder(SampleBean.class, SampleExtensionBean.class).checkEquals().loadData()
                .skip((String[]) null).test();
    }

    /**
     * Test skip can equals.
     */
    @Test
    void testSkipCanEquals() {
        JavaBeanTester.builder(SampleBean.class).loadData().test();
    }

    /**
     * Test skip can equals.
     */
    @Test
    void testSkipCanEqualsWithExtension() {
        JavaBeanTester.builder(SampleBean.class, SampleExtensionBean.class).loadData().test();
    }

    /**
     * TestSkip all as false.
     */
    @Test
    void testSkipCanEqualsFalse() {
        JavaBeanTester.builder(SampleBean.class).checkEquals(false).checkSerializable(false).loadData(false).test();
    }

    /**
     * Test skip all as false.
     */
    @Test
    void testSkipCanEqualsFalseWithExtension() {
        JavaBeanTester.builder(SampleBean.class, SampleExtensionBean.class).checkEquals(false).checkSerializable(false)
                .loadData(false).test();
    }

    /**
     * Test serializable.
     */
    @Test
    void testSerializable() {
        JavaBeanTester.builder(SerializableBean.class).checkSerializable().test();
    }

    /**
     * Test skip strict serialization accepts equal copy.
     */
    @Test
    void testSkipStrictSerializationAcceptsEqualCopy() {
        JavaBeanTester.builder(SerializableBean.class).checkSerializable().skipStrictSerializable().test();
    }

    /**
     * Test skip strict serialization still reports read failure.
     */
    @Test
    void testSkipStrictSerializationStillReportsReadFailure() {
        final AssertionFailedError failure = Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(SerializableWithFailingReadObject.class, null).checkSerializable()
                        .skipStrictSerializable().checkEquals(false).checkConstructor(false).checkClear(false).test());
        Assertions.assertTrue(failure.getMessage().contains("deserialize-failure"));
    }

    /**
     * Test strict serialization detects lost transient list.
     */
    @Test
    void testStrictSerializationDetectsLostTransientList() {
        final AssertionFailedError failure = Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(TransientListBean.class, null).checkSerializable().checkEquals(false)
                        .checkConstructor(false).checkClear(false).test());
        Assertions.assertEquals(List.of("first", "second"),
                ((TransientListBean) failure.getExpected().getValue()).items);
        Assertions.assertNull(((TransientListBean) failure.getActual().getValue()).items);
    }

    /**
     * Test strict serialization accepts restored transient list.
     */
    @Test
    void testStrictSerializationAcceptsRestoredTransientList() {
        JavaBeanTester.builder(RestoredListBean.class, null).checkSerializable().checkEquals(false)
                .checkConstructor(false).checkClear(false).test();
    }

    /**
     * The Class TransientListBean.
     */
    public static class TransientListBean implements java.io.Serializable {
        /** The serial version uid. */
        private static final long serialVersionUID = 1L;

        /** The items. */
        protected transient List<Object> items = new ArrayList<>(List.of("first", "second"));

        /**
         * Instantiates a new transient list bean.
         */
        public TransientListBean() {
        }

        @Override
        public boolean equals(final Object other) {
            return other instanceof TransientListBean bean && Objects.equals(this.items, bean.items);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(this.items);
        }
    }

    /**
     * The Class RestoredListBean.
     */
    public static class RestoredListBean extends TransientListBean {
        /** The serial version uid. */
        private static final long serialVersionUID = 1L;

        /**
         * Instantiates a new restored list bean.
         */
        public RestoredListBean() {
        }

        /**
         * Write object.
         *
         * @param stream
         *            the stream
         *
         * @throws IOException
         *             the io exception
         */
        private void writeObject(final ObjectOutputStream stream) throws IOException {
            stream.defaultWriteObject();
            stream.writeObject(this.items);
        }

        /**
         * Read object.
         *
         * @param stream
         *            the stream
         *
         * @throws IOException
         *             the io exception
         * @throws ClassNotFoundException
         *             the class not found exception
         */
        private void readObject(final ObjectInputStream stream) throws IOException, ClassNotFoundException {
            stream.defaultReadObject();
            this.items = new ArrayList<>((List<?>) stream.readObject());
        }
    }

    /**
     * A nested field uses identity equality.
     */
    @Test
    void testSkipStrictSerializationAcceptsUnequalCopy() {
        JavaBeanTester.builder(BeanWithIdentityBasedField.class).checkSerializable().skipStrictSerializable().test();
    }

    /**
     * A non-serializable element prevents writing the list.
     *
     * @throws Exception
     *             generic exception.
     */
    @Test
    void testSerializationRejectsNonSerializableListElement() throws Exception {
        final SerializableListBean bean = new SerializableListBean();
        bean.getList().add(new Object());

        Assertions.assertThrows(NotSerializableException.class, () -> {
            JavaBeanTesterTest.serialize(bean);
        });
    }

    /**
     * Test clear.
     */
    @Test
    void testClear() {
        JavaBeanTester.builder(SerializableBean.class).checkClear().test();
    }

    /**
     * Test clear false.
     */
    @Test
    void testClearFalse() {
        JavaBeanTester.builder(SerializableBean.class).checkClear(false).test();
    }

    /**
     * Test constructor.
     */
    @Test
    void testConstructor() {
        JavaBeanTester.builder(SerializableBean.class).checkConstructor().test();
    }

    /**
     * Test constructor false.
     */
    @Test
    void testConstructorFalse() {
        JavaBeanTester.builder(SerializableBean.class).checkConstructor(false).test();
    }

    /**
     * Test multi constructor.
     */
    @Test
    void testMultiConstructor() {
        JavaBeanTester.builder(MultiConstructorBean.class).test();
    }

    /**
     * Test multi constructor null extension.
     */
    @Test
    void testMultiConstructorNullExtension() {
        JavaBeanTester.builder(MultiConstructorBean.class, null).checkEquals().test();
    }

    /**
     * Test temporary single mode.
     */
    // TODO 1/12/2019 JWL Temporary until we start using internalized extension logic
    @Test
    void testTemporarySingleMode() {
        final JavaBeanTesterBuilder<String, Object> builder = new JavaBeanTesterBuilder<>(String.class);
        final JavaBeanTesterWorker<String, Object> worker = Whitebox.getInternalState(builder, "worker");
        Assertions.assertEquals(String.class, worker.getClazz());
    }

    /**
     * Test sample lombok builder.
     */
    @Test
    void testSampleLombokBuilder() {
        JavaBeanTester.builder(SampleLombokBuilder.class).checkEquals().checkConstructor().checkClear().loadData()
                .test();
    }

    /**
     * Test sample lombok builder null extension.
     */
    @Test
    void testSampleLombokBuilderNullExtension() {
        JavaBeanTester.builder(SampleLombokBuilder.class, null).checkEquals().checkConstructor().checkClear().loadData()
                .test();
    }

    /**
     * Test can equal interceptor.
     */
    @Test
    void testCanEqualInterceptor() {
        final JavaBeanTester.CanEqualInterceptor interceptor = new JavaBeanTester.CanEqualInterceptor();
        Assertions.assertNotNull(interceptor);
        Assertions.assertTrue(
                JavaBeanTester.CanEqualInterceptor.canEqual(new TypeDescription.ForLoadedType(SampleBean.class)));
        Assertions.assertFalse(JavaBeanTester.CanEqualInterceptor.canEqual(new Object()));
    }

    /**
     * Test instance of equals interceptor.
     */
    @Test
    void testInstanceOfEqualsInterceptor() {
        final JavaBeanTester.InstanceOfEqualsInterceptor interceptor = new JavaBeanTester.InstanceOfEqualsInterceptor();
        Assertions.assertNotNull(interceptor);

        final HashValue sameLeft = new HashValue(10);
        final HashValue sameRight = new HashValue(10);
        final HashValue different = new HashValue(11);

        Assertions.assertTrue(JavaBeanTester.InstanceOfEqualsInterceptor.equals(null, null));
        Assertions.assertFalse(JavaBeanTester.InstanceOfEqualsInterceptor.equals(null, sameLeft));
        Assertions.assertTrue(JavaBeanTester.InstanceOfEqualsInterceptor.equals(sameLeft, sameLeft));
        Assertions.assertFalse(JavaBeanTester.InstanceOfEqualsInterceptor.equals(sameLeft, null));
        Assertions.assertFalse(JavaBeanTester.InstanceOfEqualsInterceptor.equals(sameLeft, "other-type"));
        Assertions.assertFalse(JavaBeanTester.InstanceOfEqualsInterceptor.equals(sameLeft, sameRight));
        Assertions.assertTrue(JavaBeanTester.InstanceOfEqualsInterceptor.equals("value", new String("value")));
        Assertions.assertFalse(JavaBeanTester.InstanceOfEqualsInterceptor.equals(sameLeft, different));
    }

    /**
     * Test that checkSerializable() on a non-Serializable class calls Assertions.fail (covers L338-true + L339 in
     * JavaBeanTesterWorker).
     */
    @Test
    void testCheckSerializableOnNonSerializableClassFails() {
        Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(SimpleNonSerializableBean.class, null).checkSerializable().test());
    }

    /**
     * Test that EqualsVerifier failure is swallowed (covers L440-441 in JavaBeanTesterWorker).
     */
    @Test
    void testCheckEqualsSwallowsEqualsVerifierFailure() {
        // IdentityEqualsStringBean uses == for String comparison; EqualsVerifier creates non-interned strings
        // so it fails – but the error is caught and logged, not propagated.
        // Pass null extension to skip processExtensionEqualsHashCodeToStringSymmetricTest entirely.
        // The worker's own checks still pass because ValueBuilder always provides the same interned "TEST_VALUE".
        JavaBeanTester.builder(IdentityEqualsStringBean.class, null).checkEquals().loadData().test();
    }

    /**
     * Externalizable beans can also skip equality checking.
     */
    @Test
    void testExternalizableBean() {
        JavaBeanTester.builder(SampleExternalizableBean.class).checkSerializable().skipStrictSerializable().test();
    }

    /**
     * Test that a Serializable class with a non-serializable field triggers IOException in canSerialize (L372-375).
     */
    @Test
    void testSerializableWithNonSerializableFieldFails() {
        Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(SerializableWithThreadFieldBean.class).checkSerializable().test());
    }

    /**
     * Test unconstructable extension explains bypass.
     */
    @Test
    void testUnconstructableExtensionExplainsBypass() {
        final AssertionFailedError error = Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(SampleBean.class, Runnable.class).testObjectMethods());
        Assertions.assertTrue(error.getMessage().contains("java.lang.Runnable"));
        Assertions.assertTrue(error.getMessage().contains("JavaBeanTester.builder(SampleBean.class, null)"));
    }

    /**
     * Test extension generation failure explains bypass.
     */
    @Test
    void testExtensionGenerationFailureExplainsBypass() {
        final IllegalStateException error = Assertions.assertThrows(IllegalStateException.class,
                () -> JavaBeanTester.builder(Date.class));
        Assertions.assertNotNull(error.getCause());
        Assertions.assertTrue(error.getMessage().contains("java.util.Date"));
        Assertions.assertTrue(error.getMessage().contains("JavaBeanTester.builder(Date.class, null)"));
    }

    /**
     * Test that Date.class exercises the date-normalization guard (L231+).
     */
    @Test
    void testDateBeanGetterSetter() {
        // Pass null extension to bypass ByteBuddy (forbidden to subclass java.util.Date)
        JavaBeanTester.builder(Date.class, null).loadData().test();
    }

    /**
     * Test getter setter failure is reported.
     */
    @Test
    void testGetterSetterFailureIsReported() {
        Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(GetterSetterThrowingBean.class, null).loadData().checkEquals(false)
                        .checkConstructor(false).checkClear(false).checkSerializable(false).test());
    }

    /**
     * Test clear failure is reported.
     */
    @Test
    void testClearFailureIsReported() {
        Assertions.assertThrows(AssertionFailedError.class, () -> JavaBeanTester.builder(ClearThrowingBean.class, null)
                .checkClear().checkEquals(false).checkConstructor(false).checkSerializable(false).test());
    }

    /**
     * Test constructor failure is reported.
     */
    @Test
    void testConstructorFailureIsReported() {
        Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(ConstructorThrowingBean.class, null).checkConstructor().checkEquals(false)
                        .checkClear(false).checkSerializable(false).test());
    }

    /**
     * Test check serializable failure branch.
     */
    @Test
    void testCheckSerializableFailureBranch() {
        Assertions.assertThrows(AssertionFailedError.class, () -> JavaBeanTester.builder(Object.class, null)
                .checkSerializable().checkEquals(false).checkConstructor(false).checkClear(false).test());
    }

    /**
     * Test deserialize failure is reported.
     */
    @Test
    void testDeserializeFailureIsReported() {
        Assertions.assertThrows(AssertionFailedError.class,
                () -> JavaBeanTester.builder(SerializableWithFailingReadObject.class, null).checkSerializable()
                        .checkEquals(false).checkConstructor(false).checkClear(false).test());
    }

    /**
     * Test process class copy failure is swallowed.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testProcessClassCopyFailureIsSwallowed() throws Exception {
        CopyFailureAfterLoadBean.resetSetCalls();
        final JavaBeanTesterWorker<CopyFailureAfterLoadBean, Object> worker = new JavaBeanTesterWorker<>(
                CopyFailureAfterLoadBean.class);
        worker.setLoadData(com.codebox.enums.LoadData.ON);
        Whitebox.invokeMethod(worker, "processClassEqualsHashCodeToStringSymmetricTest", new CopyFailureAfterLoadBean(),
                new CopyFailureAfterLoadBean());
    }

    /**
     * Test process extension copy failure is swallowed.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testProcessExtensionCopyFailureIsSwallowed() throws Exception {
        final JavaBeanTesterWorker<NoSetterBaseBean, ExtensionCopyFailureBean> worker = new JavaBeanTesterWorker<>(
                NoSetterBaseBean.class, ExtensionCopyFailureBean.class);
        worker.setLoadData(com.codebox.enums.LoadData.ON);
        Whitebox.invokeMethod(worker, "processExtensionEqualsHashCodeToStringSymmetricTest", new NoSetterBaseBean(),
                new ExtensionCopyFailureBean());
    }

    /**
     * Test equals setter failure is reported.
     */
    @Test
    void testEqualsSetterFailureIsReported() {
        final JavaBeanTesterWorker<EqualsSetterThrowingBean, Object> worker = new JavaBeanTesterWorker<>(
                EqualsSetterThrowingBean.class);
        worker.setLoadData(com.codebox.enums.LoadData.ON);
        Assertions.assertThrows(AssertionFailedError.class,
                () -> worker.equalsTests(new EqualsSetterThrowingBean(), new EqualsSetterThrowingBean()));
    }

    /**
     * Serialize.
     *
     * @param <T>
     *            the generic type
     * @param object
     *            the object
     *
     * @return the t
     *
     * @throws Exception
     *             the exception
     */
    @SuppressWarnings("unchecked")
    private static <T> T serialize(final T object) throws Exception {
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        new ObjectOutputStream(baos).writeObject(object);

        final ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        return (T) new ObjectInputStream(bais).readObject();
    }

    /**
     * Test that a class with a setter-only property (no getter recognized by Introspector) triggers the boolean-wrapper
     * patch branch in equalsTests (L633 true branch and L636 try block).
     */
    @Test
    void testEqualsWithSetterOnlyProperty() {
        var instance = new SetterOnlyBean();
        var expected = new SetterOnlyBean();
        JavaBeanTester.builder(SetterOnlyBean.class, null).testEquals(instance, expected);
    }

    /**
     * The Class SetterOnlyBean – has a setter but no getter so that equalsTests hits the getter==null patch (L633).
     */
    static class SetterOnlyBean {
        /** The value – no getter, only a setter. */
        @SuppressWarnings("unused")
        private String value;

        /**
         * Instantiates a new setter only bean.
         */
        SetterOnlyBean() {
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
     * The Class GetterSetterThrowingBean.
     */
    public static class GetterSetterThrowingBean {
        /** The value. */
        private String value;

        /**
         * Instantiates a new getter setter throwing bean.
         */
        public GetterSetterThrowingBean() {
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
            throw new IllegalStateException("setter-failure");
        }
    }

    /**
     * The Class ClearThrowingBean.
     */
    public static class ClearThrowingBean {
        /**
         * Instantiates a new clear throwing bean.
         */
        public ClearThrowingBean() {
        }

        /**
         * Clear.
         */
        public void clear() {
            throw new IllegalStateException("clear-failure");
        }
    }

    /**
     * The Class ConstructorThrowingBean.
     */
    public static class ConstructorThrowingBean {
        /**
         * Instantiates a new constructor throwing bean.
         */
        public ConstructorThrowingBean() {
        }

        /**
         * Instantiates a new constructor throwing bean.
         *
         * @param value
         *            the value
         */
        public ConstructorThrowingBean(final String value) {
            throw new IllegalStateException(value);
        }
    }

    /**
     * The Class SerializableWithFailingReadObject.
     */
    public static class SerializableWithFailingReadObject implements java.io.Serializable {
        /** The serial version uid. */
        private static final long serialVersionUID = 1L;

        /** The value. */
        private String value = "ok";

        /**
         * Instantiates a new serializable with failing read object.
         */
        public SerializableWithFailingReadObject() {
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

        /**
         * Read object.
         *
         * @param stream
         *            the stream
         *
         * @throws IOException
         *             the io exception
         */
        @SuppressWarnings("unused")
        private void readObject(final ObjectInputStream stream) throws IOException {
            throw new IOException("deserialize-failure");
        }
    }

    /**
     * The Class CopyFailureAfterLoadBean.
     */
    public static class CopyFailureAfterLoadBean {
        /** The set calls. */
        private static int setCalls;

        /** The value. */
        private String value;

        /**
         * Instantiates a new copy failure after load bean.
         */
        public CopyFailureAfterLoadBean() {
        }

        /**
         * Reset set calls.
         */
        static void resetSetCalls() {
            setCalls = 0;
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
            // Count only the first write to each bean. Alternate samples reuse the probe.
            if (this.value == null && ++setCalls >= 5) {
                throw new IllegalStateException("copy-failure");
            }
            this.value = value;
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.value);
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof CopyFailureAfterLoadBean other)) {
                return false;
            }
            return Objects.equals(this.value, other.value);
        }
    }

    /**
     * The Class NoSetterBaseBean.
     */
    public static class NoSetterBaseBean {
        /**
         * Instantiates a new no setter base bean.
         */
        public NoSetterBaseBean() {
        }
    }

    /**
     * The Class ExtensionCopyFailureBean.
     */
    public static class ExtensionCopyFailureBean {
        /**
         * Instantiates a new extension copy failure bean.
         */
        public ExtensionCopyFailureBean() {
        }

        /**
         * Gets the value.
         *
         * @return the value
         */
        public String getValue() {
            return "value";
        }

        /**
         * Sets the value.
         *
         * @param value
         *            the value
         */
        public void setValue(final String value) {
            throw new IllegalStateException("extension-copy-failure");
        }
    }

    /**
     * The Class EqualsSetterThrowingBean.
     */
    public static class EqualsSetterThrowingBean {
        /** The value. */
        private String value;

        /**
         * Instantiates a new equals setter throwing bean.
         */
        public EqualsSetterThrowingBean() {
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
            throw new IllegalStateException("equals-failure");
        }
    }

    /**
     * Bean with no custom equals/hashCode – causes EqualsVerifier to fail.
     */
    static final class HashValue {
        /** The hash code. */
        private final int hashCode;

        /**
         * Instantiates a new hash value.
         *
         * @param hashCode
         *            the hash code
         */
        HashValue(final int hashCode) {
            this.hashCode = hashCode;
        }

        @Override
        public int hashCode() {
            return this.hashCode;
        }
    }

}
