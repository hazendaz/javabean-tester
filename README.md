# javabean-tester

[![Java CI](https://github.com/hazendaz/javabean-tester/actions/workflows/ci.yaml/badge.svg)](https://github.com/hazendaz/javabean-tester/actions/workflows/ci.yaml)
[![Coverage Status](https://coveralls.io/repos/github/hazendaz/javabean-tester/badge.svg?branch=master)](https://coveralls.io/github/hazendaz/javabean-tester?branch=master)
[![Renovate enabled](https://img.shields.io/badge/renovate-enabled-brightgreen.svg)](https://renovatebot.com/)
[![Maven Central](https://img.shields.io/maven-central/v/com.github.hazendaz/javabean-tester)](https://maven-badges.herokuapp.com/maven-central/com.github.hazendaz/javabean-tester)
[![Project Stats](https://www.openhub.net/p/javabean-tester/widgets/project_thin_badge.gif)](https://www.openhub.net/p/javabean-tester)
[![Apache 2](http://img.shields.io/badge/license-Apache%202-blue.svg)](http://www.apache.org/licenses/LICENSE-2.0)

## Latest Release

You can download source binaries from our [releases page](https://github.com/hazendaz/javabean-tester/releases) and release binaries from [Maven central](https://search.maven.org/search?q=g:com.github.hazendaz%20AND%20a:javabean-tester)

Alternatively you can pull it using Maven:

```xml
<dependency>
  <groupId>com.github.hazendaz</groupId>
  <artifactId>javabean-tester</artifactId>
  <version>2.13.0</version>
  <scope>test</scope>
</dependency>
```

Or using Gradle:

```groovy
testImplementation 'com.github.hazendaz:javabean-tester:2.13.0'
```

Information for other build frameworks can be found [here](http://hazendaz.github.io/javabean-tester/dependency-info.html).

Requires Java 17 or later.

## Migrating from 2.x to 3.0

To try the development build, use `3.0.0-SNAPSHOT` from your local or configured snapshot repository.
The group ID, artifact ID and Java 17 requirement are unchanged from 2.13.0. Rerun your tests after upgrading.

* **Skipped properties.** Unknown names now fail the test. Remove stale entries and use JavaBeans property
  names, including the full path for nested properties such as `skip("home.zipCode")`. Skips also apply to
  data generation, copying and equality checks that modify properties.
* **Serialization.** In 2.13.0, `skipStrictSerializable()` required the deserialized bean to differ from the
  original. It now skips the equality comparison. Both serialization and deserialization must still succeed.
  If you rely on the objects being unequal, assert that explicitly in your test.
* **Equality and hash codes.** Equal objects must have equal hash codes, but unequal objects may share one.
  A hash collision alone no longer fails a test. To make EqualsVerifier assertion failures fail the test
  instead of logging a warning, opt in with `strictEqualsVerifier()`.

## Sites

* [site-page](http://hazendaz.github.io/javabean-tester/)
* [sonarqube](https://sonarqube.com/dashboard/index?id=com.github.hazendaz:javabean-tester)

Javabean Tester is a reflection based library for testing java beans.  Effectively test constructors, clear, getters/setters, hashcode, toString, equals, and serializable are correct.

## Left Codebox and fork network

Portions of the initial baseline (getter/setter test) were contributed by Rob Dawson ([codebox](https://github.com/codebox)).  
This project has since evolved into a full-featured version and is the primary maintained fork.  
Pull requests and issues are welcome; the original CodeBox version exists separately and lacks the additional features here.

See historical discussion here:
- [Pull Request #2](https://github.com/codebox/javabean-tester/pull/2)
- [Issue #3](https://github.com/codebox/javabean-tester/issues/3)

## Builder API documentation

The fluent builder is the supported entry point for configuring tests.

* [Builder quick start and migration guide](docs/builder-pattern.md)
* [Additional project notes](docs/README.md)

## Builder quick start

Run the standard bean checks:

```java
JavaBeanTester.builder(Test.class).test();
```

Add equals, hashCode, toString, and canEqual verification:

```java
JavaBeanTester.builder(Test.class).checkEquals().loadData().test();
```

Test two existing instances:

```java
JavaBeanTester.builder(Test.class).loadData().testEquals(instance1, instance2);
```

Skip selected bean properties:

```java
JavaBeanTester.builder(Test.class).checkEquals().loadData().skip("fieldToSkip").test();
```

Use an explicit extension type when you do not want the generated one:

```java
JavaBeanTester.builder(Test.class, Extension.class).checkEquals().test();
```

Test a private constructor:

```java
JavaBeanTester.builder(Test.class).testPrivateConstructor();
```

### Builder options

* `iterations(count)` runs the selected test the specified number of times. The default is one run.
* `checkEquals()` enables equals/hashCode/toString/canEqual verification.
* `strictEqualsVerifier()` enables `checkEquals()` and fails the test if EqualsVerifier reports an assertion failure.
* `checkSerializable()` fails fast when the class under test is not serializable and validates serializable round-tripping.
* `loadData()` asks the tester to populate nested values when sample data is needed.
* `skipStrictSerializable()` skips the equality comparison after a serialization round trip. Serialization and deserialization must still succeed.
* `skip("propertyName")` excludes properties from population, accessor checks, equality test mutations and copying.

### Skipping properties

Use a dotted path to skip a property on one nested bean while testing the same property on another:

```java
JavaBeanTester.builder(Person.class)
    .loadData()
    .skip("password", "home.zipCode")
    .checkEquals()
    .test();
```

The tester skips `password` on the person and `zipCode` on the home address. It still tests `work.zipCode`.
Each path segment must match a JavaBeans property on its declared type. The tester checks paths even when
nested loading is disabled. Skipping a parent skips its entire branch, including any supplier for that property.

Skips also apply when copying the bean and its generated extension. They do not change constructor arguments
or the behavior of the bean's own methods. EqualsVerifier still checks the whole class. Skipping an accessor
does not require the bean to exclude that field from `equals()`.

### Equality and hash codes

By default, `checkEquals()` logs EqualsVerifier assertion failures as warnings and continues with the library's
own checks. To fail immediately with the original EqualsVerifier message, use:

```java
JavaBeanTester.builder(Person.class).strictEqualsVerifier().test();
```

Strict mode uses the same EqualsVerifier configuration as the default mode. It also applies to
`testObjectMethods()` and runs EqualsVerifier before `testEquals(instance, expected)` checks the supplied objects.
Calling `strictEqualsVerifier(false)` restores the default behavior without disabling previously enabled checks.

Equal objects must have equal hash codes. Unequal objects may share a hash code, including a bean and its
extension. The tester uses `equals()` to decide whether objects are equal.

If all supplied values match the bean's initial values (for example, `false` for a boolean), the populated
bean is expected to remain equal to a fresh bean. When testing prepared objects, `testEquals(instance, expected)`
restores each property it changes, even if a supplier or assertion fails.

### Getter and setter checks

For strings, primitives and their boxed types, the tester writes two different values to the same test bean
and checks the getter after each write. For example, it checks both `true` and `false` so a getter that always
returns `true` fails. A custom supplier replaces these built-in samples. The instance passed to `testInstance`
keeps the standard or supplied value.

With `loadData()`, the tester assigns populated nested beans to their parent when the child type has a public
no-argument constructor. If a type repeats on the current path, the tester creates that child without populating
it further. Other branches are populated independently.

```java
Person person = new Person();
JavaBeanTester.builder(Person.class).loadData().testInstance(person);
// If Person has an Address bean with a String city property, person.getAddress().getCity() is "TEST_VALUE".
```

During equality checks, generated children that inherit `Object.equals` share one instance per type within the
comparison so that identical inputs compare equal.

### Custom test data

Use `valueForType` to supply values for an exact declared type and `valueForProperty` to override a named
property on the bean under test. Both accept a Java `Supplier`, so you can pass a lambda or a method reference
to an existing data generator.

```java
JavaBeanTester.builder(Person.class)
    .valueForType(String.class, () -> "Sample")
    .valueForProperty("email", () -> "person@example.com")
    .valueForProperty("age", () -> 42)
    .test();
```

Here, `email` gets the supplied address, other strings get `"Sample"`, and `age` gets `42`. A property supplier
takes precedence over a type supplier regardless of registration order. The tester then tries its built-in
defaults followed by any registered fallback providers.

* Type suppliers also apply to constructor arguments and nested properties tested with `loadData()`.
  Register `int.class` and `Integer.class` separately if you need both.
* `valueForProperty` requires a getter and setter with matching types. Unknown, read-only and write-only
  properties fail validation before the supplier runs. A boxed `Boolean isActive()` getter paired with
  `setActive(Boolean)` is supported. Skipped properties never call their suppliers.
* Suppliers are local to the builder and can run multiple times. For equality checks, return consistent values
  for equivalent beans. During `testEquals`, a nested bean receives an alternate sample and then `null`
  before its original value is restored. An explicit property or type supplier replaces both samples.

The tester checks each supplied value before passing it to a setter or constructor. Reference types accept
`null` or any assignable value. Primitive types require the matching wrapper, such as `Integer` for `int`.
For example, returning `"42"` for an `int` property fails with a message naming the bean and property and
reporting `expected int but got java.lang.String`. The check uses the declared runtime type and does not
inspect generic collection elements.

### Fallback value providers

Use `valueProvider` to handle types the tester cannot generate itself. For example, if an order has a
property declared as the `CustomerId` interface, a provider can supply a concrete implementation:

```java
JavaBeanTester.builder(Order.class)
    .valueProvider(type -> type == CustomerId.class
        ? Optional.of(new LocalCustomerId(42))
        : Optional.empty())
    .loadData()
    .test();
```

The callback receives the declared `Class<?>` and returns a `java.util.Optional`. You can register multiple
providers or pass a method reference to a shared generator. Providers run in registration order. The first
nonempty result must be assignable to the requested type. Return `Optional.empty()` to try the next provider.
If all providers decline, the tester logs a warning and returns `null`.

Providers apply to constructor arguments and nested properties as well as the bean's own properties.
They are local to the builder and never replace an explicit supplier, a built-in value or the null sample
in `testEquals`. Use `valueForType` to override an existing default.

### Repeating a test

Use `iterations(count)` with a changing supplier to exercise several inputs in one test. This example
checks ages 17, 18 and 19 in order:

```java
java.util.concurrent.atomic.AtomicInteger age = new java.util.concurrent.atomic.AtomicInteger(17);
JavaBeanTester.builder(Person.class)
    .iterations(3)
    .valueForProperty("age", age::getAndIncrement)
    .test();
```

The count must be positive. Each iteration runs the entire selected test and stops on the first failure.
`test()` creates fresh beans, while `testInstance` and `testEquals` reuse the objects you pass in.
After a successful `testInstance` call, the instance holds the last run's values. Repeating a test does
not randomize the built-in samples or multiply the iteration count for nested beans.
