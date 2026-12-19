package com.pereira_a.sky;

import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;
import org.jspecify.annotations.NullMarked;

@AnalyzeClasses(packages = "com.pereira_a.sky", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule featureLayers = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .withOptionalLayers(true)
            .layer("Api")
            .definedBy("com.pereira_a.sky.*.api..")
            .layer("Service")
            .definedBy("com.pereira_a.sky.*.service..")
            .layer("Persistence")
            .definedBy("com.pereira_a.sky.*.persistence..")
            .whereLayer("Api")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Service")
            .mayOnlyBeAccessedByLayers("Api")
            .whereLayer("Persistence")
            .mayOnlyBeAccessedByLayers("Service")
            // Remove allowEmptyShould once the first feature classes exist (T01).
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule serviceAndPersistenceDoNotDependOnApi = noClasses()
            .that()
            .resideInAnyPackage("..service..", "..persistence..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..api..")
            // Remove allowEmptyShould once the first feature classes exist (T01).
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule userDoesNotUseExternalProjectPersistence = noClasses()
            .that()
            .resideInAPackage("com.pereira_a.sky.user..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.pereira_a.sky.externalproject.persistence..")
            // Remove allowEmptyShould once the first feature classes exist (T01).
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule externalProjectDoesNotUseUserPersistence = noClasses()
            .that()
            .resideInAPackage("com.pereira_a.sky.externalproject..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.pereira_a.sky.user.persistence..")
            // Remove allowEmptyShould once the first feature classes exist (T01).
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule noCyclesBetweenSlices = slices().matching("com.pereira_a.sky.(*)..")
            .should()
            .beFreeOfCycles()
            // Remove allowEmptyShould once the first feature classes exist (T01).
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule commonDoesNotDependOnFeatures = noClasses()
            .that()
            .resideInAPackage("com.pereira_a.sky.common..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("com.pereira_a.sky.user..", "com.pereira_a.sky.externalproject..")
            // Remove allowEmptyShould once the first feature classes exist (T01).
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule nullMarkedPackages = classes().should(resideInNullMarkedPackage());

    @ArchTest
    static final ArchRule noJavaxDependencies =
            noClasses().should().dependOnClassesThat().resideInAPackage("javax..");

    @ArchTest
    static final ArchRule onlyJSpecifyNullable = noClasses()
            .should()
            .dependOnClassesThat(name("org.springframework.lang.Nullable")
                    .or(name("javax.annotation.Nullable"))
                    .or(name("jakarta.annotation.Nullable")));

    @ArchTest
    static final ArchRule noFieldInjection = GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION
            // Remove allowEmptyShould once the first feature classes exist (T01).
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule noStandardStreams = GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

    @ArchTest
    static final ArchRule noJavaUtilLogging = GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

    private static ArchCondition<JavaClass> resideInNullMarkedPackage() {
        return new ArchCondition<>("reside in a package annotated with @NullMarked") {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                boolean satisfied = javaClass.getPackage().isAnnotatedWith(NullMarked.class);
                String message = javaClass.getFullName() + " is in package " + javaClass.getPackageName()
                        + ", which is not annotated with @NullMarked";
                events.add(new SimpleConditionEvent(javaClass, satisfied, message));
            }
        };
    }
}
